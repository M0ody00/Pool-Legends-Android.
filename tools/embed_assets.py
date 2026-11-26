import zipfile,sys,json,hashlib
apk,pack=sys.argv[1:]
with zipfile.ZipFile(pack) as src,zipfile.ZipFile(apk,"a",compression=zipfile.ZIP_DEFLATED,compresslevel=9) as dst:
 m=json.loads(src.read("asset-manifest.json"))
 existing=set(dst.namelist())
 for name,digest in m["entries"].items():
  assert name.startswith("assets/") and name not in existing
  data=src.read(name)
  assert hashlib.sha256(data).hexdigest()==digest
  dst.writestr(name,data,compress_type=zipfile.ZIP_STORED if name.endswith(".mp3") else zipfile.ZIP_DEFLATED)
 dst.writestr("assets/asset-manifest.json",src.read("asset-manifest.json"))
print("DIRECT_ASSETS_EMBEDDED_NO_RUNTIME_COPY")
