"""Correct Godot template provider authorities in the unsigned exported APK."""
import os
import struct
import sys
import zipfile
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
U32 = struct.Struct("<I")


def fix_manifest(data):
    # Binary XML string indices remain stable by appending a pool entry.
    output = bytearray(data[:8])
    chunks = []
    pos = 8
    while pos < len(data):
        kind, header, size = struct.unpack_from("<HHI", data, pos)
        assert size >= header >= 8 and pos + size <= len(data)
        chunks.append((kind, bytearray(data[pos:pos + size])))
        pos += size
    pool = next(chunk for kind, chunk in chunks if kind == 1)
    _, header, _, count, styles, flags, start, style_start = struct.unpack_from("<HH6I", pool)
    assert not styles and not style_start, "Unexpected styled manifest strings"
    utf8 = bool(flags & 256)

    def string(index):
        if index == 0xffffffff:
            return ""
        off = start + U32.unpack_from(pool, header + index * 4)[0]
        if utf8:
            off += 2 if pool[off] & 128 else 1
            n = pool[off]
            off += 1
            if n & 128:
                n = ((n & 127) << 8) | pool[off]
                off += 1
            return pool[off:off+n].decode("utf8")
        n = struct.unpack_from("<H", pool, off)[0]
        assert n < 32768
        return pool[off+2:off+2+2*n].decode("utf-16le")

    names = {}
    package = None
    for kind, chunk in chunks:
        if kind != 0x102:
            continue
        tag = string(U32.unpack_from(chunk, 20)[0])
        first, stride, total = struct.unpack_from("<HHH", chunk, 24)
        attrs = {}
        for i in range(total):
            off = 16 + first + i * stride
            ns, key, raw = struct.unpack_from("<III", chunk, off)
            if chunk[off+15] == 3:
                attrs[(string(ns), string(key))] = (string(U32.unpack_from(chunk, off+16)[0]), off)
        ns = ANDROID[1:-1]
        if tag == "manifest":
            package = attrs[("", "package")][0]
        if tag == "provider":
            name = attrs[(ns, "name")][0]
            names[name] = (chunk, *attrs[(ns, "authorities")])
    old = package + ".fileprovider"
    new = package + ".androidx-startup"
    chunk, current, off = names["androidx.startup.InitializationProvider"]
    assert names["androidx.core.content.FileProvider"][1] == old
    if current == old:
        assert len(new) < 128 and new.isascii()
        payload = (bytes([len(new), len(new)]) + new.encode() + b'\0') if utf8 else (struct.pack("<H", len(new)) + new.encode("utf-16le") + b'\0\0')
        string_offset = len(pool) - start
        pool[header+count*4:header+count*4] = U32.pack(string_offset)
        pool.extend(payload)
        pool.extend(bytes(-len(pool) % 4))
        struct.pack_into("<II", pool, 4, len(pool), count+1)
        struct.pack_into("<II", pool, 16, flags & ~1, start+4)
        for field in (off+8, off+16):
            U32.pack_into(chunk, field, count)
    elif current != new:
        raise ValueError("Unexpected startup provider authority: " + current)
    authorities = [new if n == "androidx.startup.InitializationProvider" else entry[1] for n, entry in names.items()]
    assert len(set(authorities)) == len(authorities)
    for _, chunk in chunks:
        output.extend(chunk)
    U32.pack_into(output, 4, len(output))
    return output


if __name__ == "__main__":
    path = Path(sys.argv[1])
    temp = path.with_suffix(".repacked.apk")
    with zipfile.ZipFile(path) as src, zipfile.ZipFile(temp, "w") as dst:
        for info in src.infolist():
            content = src.read(info)
            if info.filename == "AndroidManifest.xml":
                content = fix_manifest(content)
            dst.writestr(info, content)
    os.replace(temp, path)
