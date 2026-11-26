"""Visual regression evidence, never an uncalibrated parity pass."""
import pathlib,sys,json
from PIL import Image,ImageDraw,ImageChops,ImageStat
base=pathlib.Path(sys.argv[1]);out=pathlib.Path(sys.argv[2]);out.mkdir(parents=True,exist_ok=True)
pairs=[("home","vct-home.png","axmol-home.png"),("clubs","vct-clubs.png","axmol-clubs.png"),("cues","vct-cue-list.png","axmol-cue-list.png")]
report=[]
for label,old,new in pairs:
 p=list(base.rglob(old));assert len(p)==1,f"missing/ambiguous reference {old}"
 a=Image.open(p[0]).convert("RGB");b=Image.open(pathlib.Path("/tmp")/new).convert("RGB")
 row={"screen":label,"reference_size":a.size,"native_size":b.size,"mean_absolute_rgb_difference":None,"status":"review required; dynamic values can differ"}
 if a.size==b.size:row["mean_absolute_rgb_difference"]=round(sum(ImageStat.Stat(ImageChops.difference(a,b)).mean)/3,3)
 h=min(a.height,b.height);a=a.resize((round(a.width*h/a.height),h));b=b.resize((round(b.width*h/b.height),h))
 sheet=Image.new("RGB",(a.width+b.width+12,h+34),(17,23,29));sheet.paste(a,(0,34));sheet.paste(b,(a.width+12,34));d=ImageDraw.Draw(sheet);d.text((10,9),"V4.2 reference",fill="white");d.text((a.width+22,9),"Axmol candidate",fill="white");sheet.save(out/(label+".png"));report.append(row)
(out/"report.json").write_text(json.dumps(report,indent=2))
print("VISUAL_COMPARISON_EVIDENCE_CREATED; manual acceptance required")
