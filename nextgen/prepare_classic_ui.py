"""Reusable V4.2 UI palette and original game-detail sprites for native menu port."""
import sys,pathlib,hashlib,json,plistlib
from PIL import Image,ImageDraw
from extract_classic_rooms import atlas,crop
def rgb(c):return tuple((c>>s)&255 for s in (16,8,0))
def panel(size,top,bottom,radius,border=None):
 w,h=size;im=Image.new("RGBA",size);d=ImageDraw.Draw(im)
 a,b=rgb(top),rgb(bottom)
 for y in range(h):
  f=y/max(1,h-1);d.line((0,y,w,y),fill=tuple(round(x+(z-x)*f) for x,z in zip(a,b))+(255,))
 mask=Image.new("L",size);ImageDraw.Draw(mask).rounded_rectangle((0,0,w-1,h-1),radius,fill=255);im.putalpha(mask)
 if border:ImageDraw.Draw(im).rounded_rectangle((0,0,w-1,h-1),radius,outline=rgb(border)+(255,),width=2)
 return im
def main():
 c=pathlib.Path(sys.argv[1]);out=c/"classic/ui";out.mkdir(parents=True,exist_ok=True);hd=c/"Graphics/hd"
 tex=atlas((hd/"gamedetails.pvr.ccz").read_bytes());frames=plistlib.loads((hd/"gamedetails.plist").read_bytes())["frames"]
 for n in ("avatar8ball_blue.png","avatar8ball_yellow.png","avatar8bot.png","PowerBarNonactive.png","PowerBarActive.png","PowerCue.png","ballShadow.png","ballOverlay.png","spinnBallWhite.png"):
  crop(tex,frames[n]).save(out/n)
 for n,w,h,a,b,r,border in [
 ("header",1230,84,0x243d4b,0x10232d,18,None),("homeLeft",676,544,0x162b36,0x101e29,20,None),
 ("homeRight",535,442,0x253e48,0x11232c,20,0x55747c),("clubName",515,63,0x255147,0x14322f,12,None),
 ("clubMain",640,475,0x334552,0x12252c,20,0xe8bc70),("clubSide",250,260,0x334552,0x12252c,20,0x536e76),
 ("primary",300,72,0x397d62,0x22513f,13,0x78cba1),("secondary",300,72,0x334c5e,0x1b2d39,13,0x536e80),
 ("cueRow",1222,154,0x354555,0x15232e,14,0x536e80),("cueSelected",1222,154,0x344b49,0x15232e,14,0xe8bc70)]:
  panel((w,h),a,b,r,border).save(out/(n+".png"))
 (out/"manifest.json").write_text(json.dumps({p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted(out.glob("*.png"))},sort_keys=True))
 print("CLASSIC_UI_ASSETS_READY")
if __name__=="__main__":main()
