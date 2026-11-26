"""Compose V4.2's existing 1280x720 room renderer using its original sprites and coordinates.
CPU-side offline composition, not a claim of Android Canvas pixel equality.
"""
import pathlib,sys,math,json,hashlib,shutil
from PIL import Image,ImageDraw,__version__ as pillow_version
FELT=[0x4b7819,0xb15747,0x4b8db4,0xe2a516,0x9642b6,0xf3da9a,0x4ccd32]
WOOD=[0x815033,0x53271e,0xa16d3d,0x6c392d,0x26252b,0x282b30,0x512925]
RAILS=[("tableHorizontal",104,115,1072,47),("tableHorizontalBottom",104,590,1072,32),("tableVertical",62,155,54,438),("tableVerticalRight",1164,155,54,438),("tableCorner",62,115,93,91),("tableCornerTopRight",1125,115,93,91),("tableCornerBottomLeft",62,531,93,91),("tableCornerBottomRight",1125,531,93,91)]
POCKETS=[(116,162),(640,162),(1164,162),(116,590),(640,590),(1164,590)]
def rgb(c):return ((c>>16)&255,(c>>8)&255,c&255)
def mix(a,b,t):return tuple(int(x+(y-x)*t) for x,y in zip(a,b))
def radial(w,h,center,radius,colors,positions):
 out=Image.new("RGBA",(w,h));pixels=[]
 for y in range(h):
  for x in range(w):
   t=min(1,math.hypot(x-center[0],y-center[1])/radius)
   k=next((i for i in range(1,len(positions)) if t<=positions[i]),len(positions)-1)
   q=(t-positions[k-1])/(positions[k]-positions[k-1])
   pixels.append(mix(colors[k-1],colors[k],q))
 out.putdata(pixels);return out
def sprite(dst,src,x,y,w,h,rotate=0):
 im=src.resize((w,h),Image.Resampling.BILINEAR)
 if rotate:im=im.rotate(rotate,expand=True)
 dst.alpha_composite(im,(round(x+(w-im.width)/2),round(y+(h-im.height)/2)))
def overlay(dst,fn):
 layer=Image.new("RGBA",dst.size);fn(ImageDraw.Draw(layer));dst.alpha_composite(layer)
def compose(src,room,mode):
 # The original Game board is centered over a second, full-screen room background.
 im=Image.open(src/"backgroundBlur.png").convert("RGBA").resize((1280,720),Image.Resampling.BILINEAR)
 d=ImageDraw.Draw(im)
 overlay(im,lambda d:d.rounded_rectangle((55,113,1225,633),25,fill=(0,0,0,153)))
 d=ImageDraw.Draw(im);d.rounded_rectangle((62,115,1218,622),20,fill=rgb(WOOD[room])+(255,))
 f=rgb(FELT[room]);cloth=radial(1070,452,(535,226),650,[mix(f,(255,255,255),.09)+(255,),f+(255,),mix(f,(0,0,0),.32)+(255,)],[0,.5,1])
 im.alpha_composite(cloth,(105,150))
 for name,x,y,w,h in RAILS:sprite(im,Image.open(src/(name+".png")).convert("RGBA"),x,y,w,h)
 for i,x in enumerate((146,666)):
  sprite(im,Image.open(src/("cushion0"+str(i+1)+".png")).convert("RGBA"),x,141,468,21)
  sprite(im,Image.open(src/("cushion0"+str(i+4)+".png")).convert("RGBA"),x,590,468,20,180)
 sprite(im,Image.open(src/"cushion06.png").convert("RGBA"),106-185,366,370,20,90)
 sprite(im,Image.open(src/"cushion03.png").convert("RGBA"),1174-185,366,370,20,-90)
 d=ImageDraw.Draw(im)
 for x,y in [(116+k*131,v) for k in range(1,8) if k!=4 for v in (128,611)]+[(v,162+k*107) for k in range(1,4) for v in (78,1202)]:
  d.polygon([(x,y-4),(x+4,y),(x,y+4),(x-4,y)],fill=rgb(0x1c1512)+(255,))
  d.ellipse((x-2,y-2,x+2,y+2),fill=rgb(0xead8a7)+(255,))
  d.ellipse((x-1,y-1,x,y),fill=(255,255,255,255))
 for k,(x,y) in enumerate(POCKETS):
  r=24 if k in (1,4) else 28;n=r+8
  sh=radial(2*n+1,2*n+1,(n,n),n,[(4,3,5,255),(9,8,9,201),(0,0,0,0)],[0,.72,1]);im.alpha_composite(sh,(x-n,y-n))
  pocket=radial(2*r+1,2*r+1,(r*.74,r*.68),r*1.45,[mix(rgb(WOOD[room]),(0,0,0),.35)+(255,),rgb(0x170b0d)+(255,),rgb(0x010205)+(255,)],[0,.48,1])
  mask=Image.new("L",pocket.size);ImageDraw.Draw(mask).ellipse((0,0,2*r,2*r),fill=255);pocket.putalpha(mask);im.alpha_composite(pocket,(x-r,y-r))
  ImageDraw.Draw(im).arc((x-r,y-r,x+r,y+r),200,335,fill=mix(rgb(WOOD[room]),rgb(0xc8ad86),.35)+(255,),width=2)
 def lines(d):
  if mode==6:d.line((330,174,330,578),fill=(255,255,255,85));d.arc((226,272,434,480),90,270,fill=(255,255,255,85),width=1)
  else:d.line((350,174,350,578),fill=(255,255,255,53));d.ellipse((848,374,852,378),fill=(255,255,255,119))
 overlay(im,lines)
 if mode==3:
  d=ImageDraw.Draw(im);d.rectangle((105,150,1174,601),fill=rgb(FELT[0])+(255,))
  for x,y in POCKETS:d.ellipse((x-27,y-27,x+27,y+27),fill=rgb(WOOD[room])+(255,))
 return im
def main():
 root=pathlib.Path(sys.argv[1]);content=pathlib.Path(sys.argv[2]);rooms=content/"classic/rooms";source=rooms/"manifest.json"
 key=hashlib.sha256(pathlib.Path(__file__).read_bytes()+source.read_bytes()+pillow_version.encode()).hexdigest()
 cache=root/"work/generated/classic-tables"/key
 def hashes():return {p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted(cache.glob("*.png"))}
 try:ok=len(hashes())==21 and json.loads((cache/"manifest.json").read_text())==hashes()
 except (OSError,ValueError):ok=False
 if not ok:
  if cache.exists():shutil.rmtree(cache)
  cache.mkdir(parents=True)
  for room in range(7):
   for mode in (8,6,3):compose(rooms/str(room),room,mode).save(cache/f"room{room}_{mode}.png")
  (cache/"manifest.json").write_text(json.dumps(hashes(),sort_keys=True))
  print("CLASSIC_TABLE_CACHE_MISS")
 else:print("CLASSIC_TABLE_CACHE_HIT")
 shutil.copytree(cache,content/"classic/tables",dirs_exist_ok=True)
 print("CLASSIC_TABLES_COMPOSED",len(hashes()))
if __name__=="__main__":main()
