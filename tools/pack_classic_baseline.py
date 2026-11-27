#!/usr/bin/env python3
"""Rebuild the classic asset pack from the exact known working 4.2.0 APK."""
import hashlib,json,pathlib,sys,zipfile
BASE_SHA="a435dcc24a9d7c687d7a79ed6daa9f8328693c78d7bc0af79dc51c1c5a63ff7b"
ORIGINAL_SHA="9deef520defe2acb360fe33f89aabf56a38f22b61c776d103c4a11047307e193"
def sha(data): return hashlib.sha256(data).hexdigest()
def main(source,output):
 with open(source,"rb") as f:
  if hashlib.file_digest(f,"sha256").hexdigest()!=BASE_SHA: raise ValueError("Wrong 4.2.0 baseline")
 with zipfile.ZipFile(source) as src:
  if src.testzip() is not None: raise ValueError("Corrupted baseline")
  raw=src.read("assets/asset-manifest.json"); m=json.loads(raw)
  entries=m["entries"]
  if m["count"]!=1960 or len(entries)!=1960 or m["source_sha256"]!=ORIGINAL_SHA: raise ValueError("Unexpected manifest")
  if set(entries)!={n for n in src.namelist() if n.startswith("assets/") and n!="assets/asset-manifest.json"}: raise ValueError("Unexpected assets")
  output=pathlib.Path(output);output.parent.mkdir(parents=True,exist_ok=True)
  temp=output.with_suffix(".tmp")
  try:
   with zipfile.ZipFile(temp,"w",compression=zipfile.ZIP_DEFLATED) as dst:
    for n,h in entries.items():
     if not n.startswith("assets/") or ".." in pathlib.PurePosixPath(n).parts: raise ValueError("Unsafe resource path")
     data=src.read(n)
     if sha(data)!=h: raise ValueError("Resource mismatch: "+n)
     dst.writestr(n,data)
    dst.writestr("asset-manifest.json",raw)
   temp.replace(output)
  finally:
   temp.unlink(missing_ok=True)
 print("BASELINE_ASSETS_VERIFIED=1960")
if __name__=="__main__": main(*sys.argv[1:])
