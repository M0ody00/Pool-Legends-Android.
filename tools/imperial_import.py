#!/usr/bin/env python3
"""Offline inventory and explicit licensed equipment import. Never executes APK code."""
import argparse, hashlib, io, json, pathlib, plistlib, re, zipfile
from contextlib import ExitStack
from PIL import Image

Image.MAX_IMAGE_PIXELS = 16_000_000
PREFIX = "assets/imperial-import/"
LIMIT = 8*1024*1024
MAX_NESTED = 256*1024*1024
EVENT = re.compile(r"season|event|halloween|christmas|easter|valentine|limited.?time|battle.?pass|pool.?pass", re.I)
CANDIDATE = re.compile(r"cue|table|rail|cloth|felt|cushion|pocket", re.I)
def sha(b): return hashlib.sha256(b).hexdigest()
def safe(name):
    if not name or "\\" in name or ":" in name or name.startswith("/") or any(x in ("..",".","") for x in name.split("/")):
        raise ValueError("Unsafe path: "+name)
def read(z,n,limit=LIMIT):
    info=z.getinfo(n)
    if info.file_size>limit: raise ValueError("Oversized member "+n)
    with z.open(info) as f:
        b=f.read(limit+1)
    if len(b)>limit: raise ValueError("Oversized member "+n)
    return b
class Source:
    def __init__(self,path):
        self.stack=ExitStack()
        self.index={}
        self.archives=[]
        try:
            self.walk(self.stack.enter_context(zipfile.ZipFile(path)),"",0)
        except Exception:
            self.stack.close()
            raise
    def walk(self,z,prefix,depth):
        if len(z.infolist())>100000: raise ValueError("Too many archive members")
        seen=set()
        for e in z.infolist():
            if e.is_dir(): continue
            safe(e.filename)
            if e.filename in seen: raise ValueError("Duplicate archive path")
            seen.add(e.filename)
            name=prefix+e.filename
            if depth==0 and e.filename.lower().endswith(".apk"):
                self.archives.append(name)
                child=self.stack.enter_context(zipfile.ZipFile(io.BytesIO(read(z,e.filename,MAX_NESTED))))
                self.walk(child,name+"!",1)
            elif e.filename.lower().endswith((".png",".plist",".json",".webp")):
                self.index[name]=(z,e.filename)
    def get(self,n):
        z,name=self.index[n]; return read(z,name)
    def __enter__(self): return self
    def __exit__(self,*a): self.stack.close()
def rect(value):
    if isinstance(value,str): value=[int(x) for x in re.findall(r"-?\d+",value)]
    if not isinstance(value,(list,tuple)) or len(value)!=4 or any(type(x) is not int for x in value): raise ValueError("Invalid atlas rectangle")
    return value
def crop_asset(src,ref):
    name=ref["file"]
    if EVENT.search(name): raise ValueError("Event asset excluded")
    data=src.get(name)
    if sha(data)!=ref["sha256"]: raise ValueError("Source hash mismatch "+name)
    with Image.open(io.BytesIO(data)) as p:
        if p.width*p.height>16_000_000: raise ValueError("Image dimensions")
        img=p.convert("RGBA")
    if "frame" in ref:
        atlas=ref["atlas"]
        if EVENT.search(atlas) or EVENT.search(ref["frame"]): raise ValueError("Event frame excluded")
        raw=src.get(atlas)
        if sha(raw)!=ref["atlas_sha256"]: raise ValueError("Atlas hash mismatch")
        f=plistlib.loads(raw)["frames"][ref["frame"]]
        # Only known Cocos plist rectangle schemas. No guessed coordinates.
        x,y,w,h=rect(f.get("textureRect",f.get("frame")))
        rot=f.get("textureRotated",f.get("rotated",False))
        if type(rot) is not bool: raise ValueError("Unsupported rotation")
        sw,sh=(h,w) if rot else (w,h)
        if min(x,y)<0 or min(sw,sh)<1 or x+sw>img.width or y+sh>img.height: raise ValueError("Frame outside atlas")
        img=img.crop((x,y,x+sw,y+sh))
        if rot: img=img.transpose(Image.Transpose.ROTATE_90)
    angle=ref.get("rotate",0)
    if angle not in (0,90,180,270): raise ValueError("Rotation must be a right angle")
    if angle: img=img.rotate(angle,expand=True)
    return img
def normalize(img,kind):
    if kind=="cue":
        bounds=img.getchannel("A").getbbox()
        if not bounds: raise ValueError("Empty cue")
        img=img.crop(bounds)
        if img.height<64 or img.height<2*img.width: raise ValueError("Cue must be upright, tip up, complete and elongated")
        img.thumbnail((256,1600),Image.Resampling.LANCZOS)
    else:
        if min(img.size)<8: raise ValueError("Texture too small")
        img.thumbnail((512,512),Image.Resampling.LANCZOS)
    b=io.BytesIO(); img.save(b,format="PNG",optimize=True); return b.getvalue()
def scan(source):
    out=[]
    for name in sorted(source.index):
        if not CANDIDATE.search(name) and not name.endswith(".plist"): continue
        if name.lower().endswith(".plist"):
            try: frames=plistlib.loads(source.get(name)).get("frames",{})
            except (ValueError,TypeError,AttributeError,plistlib.InvalidFileException,KeyError): continue
            if isinstance(frames,dict):
                for frame in frames:
                    if CANDIDATE.search(frame): out.append({"file":name,"frame":frame,"excluded_by_name":bool(EVENT.search(name+" "+frame))})
        elif name.lower().endswith((".png",".webp")):
            out.append({"file":name,"sha256":sha(source.get(name)),"excluded_by_name":bool(EVENT.search(name))})
    return {"nested_apks":source.archives,"candidates":out,"note":"Candidates include UI art. No completeness or licensing inference."}
def bounded(v,lo,hi):
    if type(v) is not int or not lo<=v<=hi: raise ValueError("Rating outside range")
    return v
def color(v):
    if not isinstance(v,str) or not re.fullmatch(r"#[0-9A-Fa-f]{6}",v): raise ValueError("Expected #RRGGBB")
    return v.upper()
def prepare(source,approval):
    if approval.get("schema")!=1 or not isinstance(approval.get("license_reference"),str) or not approval["license_reference"].strip(): raise ValueError("Explicit license reference required; not proof of rights")
    cues=[];tables=[]; files={}; hashes=set(); ids=set()
    for item in approval.get("items",[]):
        if item.get("permanent") is not True: continue
        kind=item["kind"]; key=item["id"]; name=item["name"]
        if kind not in ("cue","table") or not re.fullmatch(r"[a-z0-9_-]{1,64}",key) or key in ids or not isinstance(name,str) or not 1<=len(name)<=64: raise ValueError("Invalid item ID/name/kind")
        if EVENT.search(key+" "+name): continue
        ids.add(key)
        collection=item.get("collection","imported")
        if collection not in ("miniclip","imported"): raise ValueError("Unknown collection")
        rec={"id":key,"name":name,"collection":collection}
        if kind=="cue":
            data=normalize(crop_asset(source,item["image"]),"cue"); h=sha(data)
            if h in hashes: continue
            hashes.add(h)
            rec.update({k:bounded(item[k],0,100) for k in ("power","aim","spin")})
            rec["time"]=bounded(item["time"],15,40)
            rec["image"]="cues/"+key+".png"; files[rec["image"]]=data; cues.append(rec)
        else:
            for k in ("felt","rail","metal"): rec[k]=color(item[k])
            for k in ("cloth_texture","rail_texture"):
                data=normalize(crop_asset(source,item[k]),"texture")
                path="textures/"+sha(data)+".png"; files[path]=data;rec[k]=path
            signature=(rec["felt"],rec["rail"],rec["metal"],rec["cloth_texture"],rec["rail_texture"])
            if any(tuple(t[k] for k in ("felt","rail","metal","cloth_texture","rail_texture"))==signature for t in tables): continue
            tables.append(rec)
    if len(cues)>1500 or len(tables)>500 or sum(map(len,files.values()))>160*1024*1024: raise ValueError("Import size limit")
    return {"schema":1,"cues":cues,"tables":tables,"hashes":{k:sha(v) for k,v in files.items()}},files
def pack(source,approval,out):
    m,files=prepare(source,approval)
    with zipfile.ZipFile(out,"x",zipfile.ZIP_DEFLATED) as z:
        z.writestr("catalog.json",json.dumps(m,ensure_ascii=False,sort_keys=True))
        for n,b in files.items(): z.writestr(n,b)
    return m
def embed(apk,bundle):
    with zipfile.ZipFile(bundle) as src:
        m=json.loads(read(src,"catalog.json",2*1024*1024))
        if m["schema"]!=1 or len(m["cues"])>1500 or len(m["tables"])>500: raise ValueError("Catalog limits")
        files=m["hashes"]; expected={"catalog.json",*files}
        if len(src.namelist())!=len(expected) or set(src.namelist())!=expected: raise ValueError("Unexpected pack member")
        used=set()
        ids=set()
        for kind,items in (("cue",m["cues"]),("table",m["tables"])):
            for item in items:
                key=item["id"]
                if not re.fullmatch(r"[a-z0-9_-]{1,64}",key) or key in ids or EVENT.search(key+" "+item["name"]): raise ValueError("Invalid catalog ID")
                ids.add(key)
                if item.get("collection","imported") not in ("miniclip","imported"): raise ValueError("Unknown collection")
                if kind=="cue":
                    for k in ("power","aim","spin"): bounded(item[k],0,100)
                    bounded(item["time"],15,40)
                    if item["image"]!="cues/"+key+".png": raise ValueError("Cue path")
                    used.add(item["image"])
                else:
                    for k in ("felt","rail","metal"): color(item[k])
                    for k in ("cloth_texture","rail_texture"):
                        if not re.fullmatch(r"textures/[0-9a-f]{64}\.png",item[k]): raise ValueError("Texture path")
                        used.add(item[k])
        if used!=set(files) or sum(src.getinfo(n).file_size for n in used)>160*1024*1024: raise ValueError("Unexpected asset set")
        for n,h in files.items():
            safe(n)
            b=read(src,n)
            if sha(b)!=h: raise ValueError("Pack hash mismatch")
            with Image.open(io.BytesIO(b)) as im:
                if im.format!="PNG" or im.width*im.height>1600*1600: raise ValueError("Invalid normalized image")
                if n.startswith("cues/") and (im.height<2*im.width or im.height>1600 or im.width>256): raise ValueError("Cue dimensions")
                im.verify()
        with zipfile.ZipFile(apk,"a",zipfile.ZIP_DEFLATED) as dst:
            if any(n.startswith(PREFIX) for n in dst.namelist()): raise ValueError("Import already embedded")
            for n in sorted(expected): dst.writestr(PREFIX+n,read(src,n,2*1024*1024 if n=="catalog.json" else LIMIT))
    print("IMPERIAL_IMPORT_EMBEDDED cues=%d tables=%d"%(len(m["cues"]),len(m["tables"])))
def main():
    p=argparse.ArgumentParser(description=__doc__); sub=p.add_subparsers(dest="cmd",required=True)
    a=sub.add_parser("scan");a.add_argument("source");a.add_argument("output")
    a=sub.add_parser("pack");a.add_argument("source");a.add_argument("approval");a.add_argument("output")
    a=sub.add_parser("embed");a.add_argument("apk");a.add_argument("bundle")
    a=p.parse_args()
    if a.cmd=="embed": embed(a.apk,a.bundle);return
    with Source(a.source) as source:
        if a.cmd=="scan": pathlib.Path(a.output).write_text(json.dumps(scan(source),indent=2,ensure_ascii=False),encoding="utf-8")
        else: pack(source,json.loads(pathlib.Path(a.approval).read_text(encoding="utf-8")),a.output)
if __name__=="__main__": main()
