#!/usr/bin/env python3
"""Synthetic equipment used only in public CI to exercise the private import path."""
import io,json,hashlib,zipfile,sys
from PIL import Image,ImageDraw
def png(w,h,c,kind):
 im=Image.new("RGBA",(w,h),(0,0,0,0));d=ImageDraw.Draw(im)
 if kind=="cue":
  d.rounded_rectangle((2,1,w-3,h-2),radius=4,fill=c,outline=(255,220,120,255),width=2)
  d.rectangle((4,h//2,w-5,h//2+8),fill=(65,65,65,255))
 else: d.rectangle((0,0,w,h),fill=c)
 out=io.BytesIO();im.save(out,format="PNG");return out.getvalue()
def digest(data):return hashlib.sha256(data).hexdigest()
files={};cues=[]
for i,col in enumerate([(83,125,194,255),(186,90,40,255)]):
 id="ci_fixture_"+str(i);name="cues/"+id+".png";files[name]=png(32,480,col,"cue")
 cues.append({"id":id,"name":"CI synthetic cue "+str(i+1),"collection":"miniclip","image":name,"power":70+i,"aim":70,"spin":65,"time":25,"rating_source":"Synthetic CI fixture"})
textures=[]
for col in [(32,124,159,255),(130,56,30,255)]:
 data=png(64,64,col,"texture");name="textures/"+digest(data)+".png";files[name]=data;textures.append(name)
catalog={"schema":1,"cues":cues,"tables":[{"id":"ci_fixture_table","name":"CI synthetic table","collection":"miniclip","felt":"#207C9F","rail":"#82381E","metal":"#B7BCC7","cloth_texture":textures[0],"rail_texture":textures[1]}],"hashes":{n:digest(v) for n,v in files.items()},"source_note":"Synthetic test assets only. Replace before delivering."}
with zipfile.ZipFile(sys.argv[1],"w",zipfile.ZIP_DEFLATED) as z:
 z.writestr("catalog.json",json.dumps(catalog))
 for n,d in files.items():z.writestr(n,d)
