"""Original V4.2 room sprites: decode PVR/CCZ and plist, no new designs."""
import pathlib,plistlib,re,struct,zlib,sys,hashlib,json,shutil
from PIL import Image,__version__ as pillow_version
ROOMS="moesPub rackAndRollBar slickWilliesPoolHall chateauBilliard manhattanSkyloft nineBallPalace royalSnookerClub".split()
PARTS="backgroundBlur cloth tableHorizontal tableHorizontalBottom tableVertical tableVerticalRight tableCorner tableCornerTopRight tableCornerBottomLeft tableCornerBottomRight cushion01 cushion02 cushion03 cushion04 cushion05 cushion06 pocketOutline01 pocketOutline02 pocketOutline03 pocketOutline04 pocketOutline05 pocketOutline06 pocket".split()
def nums(s):return [int(float(x)) for x in re.findall(r"-?\d+(?:\.\d+)?",s)]
def atlas(data):
 assert data[:4]==b"CCZ!" and len(data)>=16
 expected=struct.unpack_from(">I",data,12)[0];assert 52<=expected<=32*1024*1024
 dec=zlib.decompressobj();p=dec.decompress(data[16:],expected+1)
 assert len(p)==expected and dec.eof and not dec.unconsumed_tail
 header,h,w=struct.unpack_from("<3I",p)
 assert header==52 and 0<w<=4096 and 0<h<=4096 and struct.unpack_from("<I",p,24)[0]==32 and struct.unpack_from("<I",p,44)[0]==0x21525650 and len(p)==52+4*w*h
 return Image.frombytes("RGBA",(w,h),p[52:])
def crop(tex,f):
 x,y,w,h=nums(f["frame"]);rot=f.get("rotated",False);cw,ch=(h,w) if rot else (w,h)
 assert x>=0 and y>=0 and cw>0 and ch>0 and x+cw<=tex.width and y+ch<=tex.height
 im=tex.crop((x,y,x+cw,y+ch))
 if rot:im=im.transpose(Image.Transpose.ROTATE_90)
 source=nums(f.get("sourceSize",""));trim=nums(f.get("sourceColorRect",""))
 if len(source)==2 and len(trim)==4 and im.size!=tuple(source):
  assert 0<source[0]<=4096 and 0<source[1]<=4096
  out=Image.new("RGBA",source);out.paste(im,tuple(trim[:2]));im=out
 return im
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
 root=pathlib.Path(sys.argv[1]);content=pathlib.Path(sys.argv[2]);hd=content/"Graphics/hd"
 key=hashlib.sha256(pathlib.Path(__file__).read_bytes()+pillow_version.encode()+b"9deef520defe2acb360fe33f89aabf56a38f22b61c776d103c4a11047307e193").hexdigest()
 cache=root/"work/generated/classic-frames"/key
 def hashes():return {str(f.relative_to(cache)):digest(f) for f in sorted(cache.rglob("*.png"))}
 try:ok=json.loads((cache/"manifest.json").read_text())==hashes() and len(hashes())==7*len(PARTS)
 except (OSError,ValueError):ok=False
 if not ok:
  if cache.exists():shutil.rmtree(cache)
  cache.mkdir(parents=True)
  for i,r in enumerate(ROOMS):
   stem="levels-"+r+"-game";tex=atlas((hd/(stem+".pvr.ccz")).read_bytes());frames=plistlib.loads((hd/(stem+".plist")).read_bytes())["frames"]
   dest=cache/str(i);dest.mkdir()
   for part in PARTS:crop(tex,frames[part+"_"+r+".png"]).save(dest/(part+".png"))
  (cache/"manifest.json").write_text(json.dumps(hashes(),sort_keys=True))
  print("CLASSIC_ROOM_FRAME_CACHE_MISS")
 else:print("CLASSIC_ROOM_FRAME_CACHE_HIT")
 shutil.copytree(cache,content/"classic/rooms",dirs_exist_ok=True)
 print("CLASSIC_ROOM_FRAMES_EXTRACTED",7*len(PARTS))
if __name__=="__main__":main()
