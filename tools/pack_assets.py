#!/usr/bin/env python3
"""Package the byte-verified original assets. Never include or execute legacy Android code."""
import hashlib, io, json, pathlib, plistlib, re, subprocess, sys, zipfile, zlib
SHA="9deef520defe2acb360fe33f89aabf56a38f22b61c776d103c4a11047307e193"
ROOMS=["moesPub","rackAndRollBar","slickWilliesPoolHall","chateauBilliard","manhattanSkyloft","nineBallPalace","royalSnookerClub"]
HD="assets/Graphics/hd/"
work=pathlib.Path("work")
work.mkdir(exist_ok=True)
source=pathlib.Path(sys.argv[1]) if len(sys.argv)>1 else work/"reference.apk"
def digest(p):
 with p.open("rb") as stream: return hashlib.file_digest(stream,"sha256").hexdigest()
def download(url,out):
 subprocess.run(["curl","--fail","--location","--retry","2","--connect-timeout","15","--max-time","150","--max-filesize","100000000","-A","Mozilla/5.0","--output",str(out),url],check=True)
if not source.is_file():
 links=[]
 # Download the exact archived version on the builder; never accept an unverified variant.
 try:
  page=subprocess.check_output(["curl","-fsSL","--max-time","30","-A","Mozilla/5.0","https://androidapks.com/pool-live-tour/com-geewa-pltmobile/download/"]).decode("utf-8","replace")
  import html
  links+=list(dict.fromkeys(html.unescape(u) for u in re.findall(r'https://dl\.androidapksfree\.net/file/[^"\'<>\s]+',page)))
 except Exception as ex: print("Archive page lookup:",str(ex))
 links+=["https://dl.androidapksfree.net/file/094db94f3aca3cf5?e=1795824000&s=5282f51f9af660149e56dca2e7374460d98f8509afad6a8895f919228c47d155","https://d.apkpure.net/b/APK/com.geewa.PLTMobile?versionCode=209","https://d.apkpure.com/b/APK/com.geewa.PLTMobile?versionCode=209"]
 for url in links:
  try:
   download(url,source)
   if digest(source)==SHA: break
   print("Rejected archive: SHA256 differs")
  except Exception as ex: print("Source fetch failed:",str(ex))
  source.unlink(missing_ok=True)
if not source.is_file() or digest(source)!=SHA:
 raise SystemExit("Exact original APK unavailable. Provide the authorized original 1.5.9 APK as the first argument to tools/pack_assets.py. Do not substitute a different version.")
out=work/"app-assets";out.mkdir(exist_ok=True)
with zipfile.ZipFile(source) as src:
 assert src.testzip() is None
 assets=[n for n in src.namelist() if n.startswith("assets/") and not n.endswith("/")]
 assert len(assets)==1960
 assert len([n for n in assets if n.startswith(HD+"cue_") and n.endswith(".png")])==269
 music=[n for n in assets if n.startswith("assets/Sounds and Music/Music/")]
 sounds=[n for n in assets if n.startswith("assets/Sounds and Music/Sounds/")]
 assert len(music)==7 and len(sounds)==17
 for room in ROOMS:
  assert HD+room+"_MenuImage.png" in assets
  frames=plistlib.loads(src.read(HD+"levels-"+room+"-game.plist"))["frames"]
  assert len(frames)=={"moesPub":32,"rackAndRollBar":34,"slickWilliesPoolHall":33,"chateauBilliard":33,"manhattanSkyloft":33,"nineBallPalace":33,"royalSnookerClub":34}[room]
  assert HD+"levels-"+room+"-game.pvr.ccz" in assets
  assert "assets/Sounds and Music/Music/Music_"+room+".mp3" in assets
 physics=plistlib.loads(src.read("assets/gameConfiguration.plist"))["Box2D"]
 with zipfile.ZipFile(out/"classic-assets.zip","w",compression=zipfile.ZIP_DEFLATED,compresslevel=6) as dst:
  checks={}
  for name in assets:
   if ".." in pathlib.PurePosixPath(name).parts: raise ValueError("Invalid path")
   data=src.read(name)
   dst.writestr(name,data)
   checks[name]=hashlib.sha256(data).hexdigest()
  dst.writestr("asset-manifest.json",json.dumps({"source_sha256":SHA,"count":len(assets),"entries":checks,"physics":physics},sort_keys=True))
with zipfile.ZipFile(out/"classic-assets.zip") as check:
 assert check.testzip() is None
 m=json.loads(check.read("asset-manifest.json"))
 assert all(hashlib.sha256(check.read(n)).hexdigest()==h for n,h in m["entries"].items())
print("BUNDLED_ORIGINAL_ASSETS_OK count=1960 cues=269 rooms=7 music=7 sounds=17 bytes="+str((out/"classic-assets.zip").stat().st_size))
