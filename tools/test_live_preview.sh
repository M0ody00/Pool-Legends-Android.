#!/usr/bin/env bash
set -euo pipefail
PKG=com.ahmednasr.cuetour.elite.dev
DIR=/sdcard/Android/data/$PKG/files/live-preview
adb logcat -c
adb shell am start -W -n "$PKG/com.ahmednasr.velvetcuetour.MainActivity"
wait_event(){ for i in $(seq 1 25); do if adb logcat -d -s ELITE:I VCT:I | grep -q "$1"; then echo "PASS $1"; return; fi; sleep 1; done; echo "Missing $1"; exit 1; }
wait_event VCT_READY
wait_event 'LIVE_PREVIEW_APPLIED cloth=0'
adb exec-out screencap -p >/tmp/vct-live-original.png
adb shell mkdir -p "$DIR"
# Deterministic small PNG fixture; stdlib only.
python3 - <<'PY'
import struct,zlib
def chunk(n,d):return struct.pack('!I',len(d))+n+d+struct.pack('!I',zlib.crc32(n+d)&0xffffffff)
open('/tmp/preview.png','wb').write(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('!2I5B',8,8,8,2,0,0,0))+chunk(b'IDAT',zlib.compress((b'\0'+b'\x28\x5b\x46'*8)*8))+chunk(b'IEND',b''))
PY
adb push /tmp/preview.png "$DIR/lobby.png"
adb push /tmp/preview.png "$DIR/cloth.png"
printf 'cloth=285B46\naccent=10B4FF\nlobby=lobby.png\ntexture=cloth.png\nfps=30\n' >/tmp/preview.properties
adb push /tmp/preview.properties "$DIR/preview.properties"
wait_event 'LIVE_PREVIEW_APPLIED cloth=ff285b46 lobby=true texture=true fps=30'
adb exec-out screencap -p >/tmp/vct-live-changed.png
printf 'cloth=INVALID\n' >/tmp/preview.properties
adb push /tmp/preview.properties "$DIR/preview.properties"
wait_event LIVE_PREVIEW_REJECTED
adb logcat -c
adb shell rm "$DIR/preview.properties"
wait_event 'LIVE_PREVIEW_APPLIED cloth=0 lobby=false texture=false fps=0'
adb exec-out screencap -p >/tmp/vct-live-restored.png
adb shell pidof "$PKG"
adb shell rm "$DIR/lobby.png" "$DIR/cloth.png"
echo ELITE_LIVE_PREVIEW_SMOKE_PASSED
