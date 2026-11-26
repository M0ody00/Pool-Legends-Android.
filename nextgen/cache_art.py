import hashlib,json,pathlib,shutil,subprocess,sys
from PIL import __version__ as pillow_version
root=pathlib.Path(sys.argv[1]);dest=pathlib.Path(sys.argv[2]);script=root/"nextgen/generate_art.py"
key=hashlib.sha256(script.read_bytes()+pillow_version.encode()).hexdigest()
cache=root/"work/generated/art"/key
def hashes():
 return {str(f.relative_to(cache)):hashlib.sha256(f.read_bytes()).hexdigest() for f in sorted(cache.rglob("*")) if f.is_file() and f.name!="manifest.json"}
try:ok=bool(hashes()) and json.loads((cache/"manifest.json").read_text())==hashes()
except (OSError,ValueError):ok=False
if not ok:
 if cache.exists():shutil.rmtree(cache)
 cache.mkdir(parents=True)
 subprocess.run([sys.executable,str(script),str(cache)],check=True)
 (cache/"manifest.json").write_text(json.dumps(hashes(),sort_keys=True))
 print("ART_CACHE_MISS",key)
else:print("ART_CACHE_HIT",key)
for rel in json.loads((cache/"manifest.json").read_text()):
 p=dest/rel;p.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(cache/rel,p)
