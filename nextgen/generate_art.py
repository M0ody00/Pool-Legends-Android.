"""Generate original, deterministic 2.5D textures, no external art dependencies."""
from PIL import Image, ImageDraw, ImageFilter
import math,random,sys,pathlib,wave,struct
out=pathlib.Path(sys.argv[1]);out.mkdir(parents=True,exist_ok=True)
def save(im,n): im.save(out/(n+'.png'),optimize=True)
def blend(a,b,t):return tuple(round(a[i]*(1-t)+b[i]*t) for i in range(len(a)))
def gradient(w,h,a,b):
 im=Image.new('RGB',(w,h));d=ImageDraw.Draw(im)
 for y in range(h):d.line((0,y,w,y),fill=blend(a,b,y/max(1,h-1)))
 return im
rng=random.Random(42)
im=gradient(1280,720,(6,13,26),(28,40,57)).convert('RGBA')
glow=Image.new('RGBA',im.size);d=ImageDraw.Draw(glow)
for x,y,c in [(170,150,(12,128,211,105)),(1100,120,(94,44,172,100)),(640,480,(29,153,147,85))]:d.ellipse((x-220,y-170,x+220,y+170),fill=c)
im=Image.alpha_composite(im,glow.filter(ImageFilter.GaussianBlur(100)));d=ImageDraw.Draw(im)
for i in range(9):
 x=i*160-50;d.line((x,0,x+260,720),fill=(255,255,255,9),width=2)
save(im,'lobby')
for n,a,b in [('button',(32,66,88),(15,31,46)),('button_gold',(98,77,36),(53,42,23))]:
 im=gradient(320,96,a,b).convert('RGBA');mask=Image.new('L',im.size);ImageDraw.Draw(mask).rounded_rectangle((1,1,318,94),radius=16,fill=255);im.putalpha(mask);d=ImageDraw.Draw(im);d.rounded_rectangle((1,1,318,94),radius=16,outline=(192,158,92,255) if 'gold' in n else (82,119,143,255),width=2);d.line((19,4,301,4),fill=(255,255,255,50),width=2);save(im,n)
for i,col in enumerate([(25,102,78),(24,74,133),(105,34,61),(72,48,118),(128,87,39),(20,111,119),(42,117,54)]):
 im=Image.new('RGBA',(1160,520),(0,0,0,0));d=ImageDraw.Draw(im);d.rounded_rectangle((2,2,1157,517),radius=35,fill=(26,17,14),outline=(177,123,70),width=3)
 for y in range(7,513):
  c=blend((92,52,32),(37,22,19),abs(y-260)/260);d.line((18,y,1142,y),fill=c)
 d.rounded_rectangle((8,8,1151,511),radius=29,outline=(214,168,109),width=3)
 for k in range(140):
  y=rng.randrange(10,510);x=rng.randrange(12,1090);d.line((x,y,x+rng.randrange(10,60),y),fill=(103,63,38),width=1)
 felt=Image.new('RGB',(1048,428));p=felt.load()
 for y in range(428):
  for x in range(1048):
   rad=((x-524)/600)**2+((y-214)/380)**2;noise=rng.randrange(-3,4);p[x,y]=tuple(max(0,min(255,int(v*(1.13-.32*min(1,rad))+noise))) for v in col)
 im.paste(felt,(56,46));d=ImageDraw.Draw(im)
 for k in range(10):
  shade=blend(col,(0,0,0),.55-k*.03);d.rectangle((46+k,36+k,1113-k,483-k),outline=shade,width=1)
 for x in [56,187,318,449,711,842,973,1104]:
  if x not in [56,1104]:
   for y in (19,501):d.polygon([(x,y-4),(x+4,y),(x,y+4),(x-4,y)],fill=(235,214,166))
 for y in (153,260,367):
  for x in (23,1137):d.polygon([(x,y-4),(x+4,y),(x,y+4),(x-4,y)],fill=(235,214,166))
 save(im.copy(),'carom'+str(i))
 for x,y in [(56,46),(580,46),(1104,46),(56,474),(580,474),(1104,474)]:
  for r in range(31,0,-1):
   c=blend((97,67,43),(3,4,7),1-r/32);d.ellipse((x-r,y-r,x+r,y+r),fill=c)
  d.ellipse((x-20,y-20,x+20,y+20),fill=(3,4,6));d.arc((x-30,y-30,x+30,y+30),195,340,fill=(195,153,104),width=2)
 save(im,'table'+str(i))
palette=[(235,231,218),(244,182,32),(25,80,174),(198,35,42),(107,49,162),(233,113,25),(35,130,72),(133,43,36),(19,23,29)]
from PIL import ImageFont
try: font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',24)
except: font=ImageFont.load_default()
for i in range(25):
 im=Image.new('RGBA',(96,96));p=im.load();c=palette[i if i<=8 else (i-8 if i<=15 else 3)]
 for y in range(96):
  for x in range(96):
   u=(x-47.5)/46;v=(y-47.5)/46;rr=u*u+v*v
   if rr>1:continue
   z=math.sqrt(1-rr);light=max(0,-.4*u-.6*v+.7*z);spec=max(0,-.46*u-.55*v+.69*z)**25
   base=(235,231,218) if 9<=i<=15 and abs(v)>.45 else c
   p[x,y]=tuple(min(255,int(k*(.36+.68*light)+140*spec)) for k in base)+(255,)
 if i:
  d=ImageDraw.Draw(im);d.ellipse((32,35,64,67),fill=(247,244,229));d.text((48,51),str(i),font=font,fill=(20,22,28),anchor='mm')
 save(im,'ball'+str(i))
im=Image.new('RGBA',(64,64));ImageDraw.Draw(im).ellipse((12,23,52,43),fill=(0,0,0,165));save(im.filter(ImageFilter.GaussianBlur(6)),'shadow')
im=Image.new('RGBA',(96,96));ImageDraw.Draw(im).ellipse((23,16,45,25),fill=(255,255,255,100));save(im.filter(ImageFilter.GaussianBlur(2)),'glint')
im=Image.new('RGBA',(900,30));d=ImageDraw.Draw(im)
for x in range(900):
 h=13-8*x/900;c=blend((69,33,21),(232,197,132),x/900);d.line((x,15-h,x,15+h),fill=c,width=1);d.point((x,int(15-h+2)),fill=(250,213,156))
d.rectangle((879,10,892,20),fill=(231,226,208));d.rectangle((893,10,899,20),fill=(54,132,158));save(im,'cue')
im=gradient(32,400,(184,149,76),(28,55,77));save(im,'power')
for name,freq,duration in [('hit',920,.095),('pot',170,.22),('strike',480,.12)]:
 with wave.open(str(out/(name+'.wav')),'wb') as w:
  w.setparams((1,2,22050,0,'NONE','not compressed'))
  w.writeframes(b''.join(struct.pack('<h',int(14000*math.exp(-t*34/22050)*(math.sin(2*math.pi*freq*t/22050)*.7+rng.uniform(-.1,.1)))) for t in range(int(22050*duration))))

# Mode-specific phenolic resin balls: snooker reds and six colors, unnumbered carom set.
def unnumbered_ball(color):
 im=Image.new('RGBA',(96,96)); px=im.load()
 for y in range(96):
  for x in range(96):
   u=(x-47.5)/46;v=(y-47.5)/46;r=u*u+v*v
   if r>1:continue
   z=math.sqrt(1-r);light=max(0,-.4*u-.6*v+.7*z);spec=max(0,-.46*u-.55*v+.69*z)**35
   px[x,y]=tuple(min(255,int(k*(.36+.68*light)+170*spec)) for k in color)+(255,)
 return im
snooker={0:(240,237,223),2:(246,204,28),3:(29,120,62),4:(119,69,36),5:(28,79,190),6:(236,105,155),7:(15,17,23)}
for i in range(25):
 save(unnumbered_ball(snooker.get(i,(178,20,28))),'snooker'+str(i))
for i,c in {0:(240,237,223),1:(246,199,24),3:(178,20,28)}.items():
 save(unnumbered_ball(c),'caromball'+str(i))

# Wide modern lobby hero: layered table silhouette, pool-room pendant and pool cue.
for i in range(7):
 room=Image.new('RGBA',(900,550),(0,0,0,0));d=ImageDraw.Draw(room)
 d.ellipse((125,345,775,525),fill=(0,0,0,160));room=room.filter(ImageFilter.GaussianBlur(30));d=ImageDraw.Draw(room)
 for x in (305,450,595):
  d.line((x,0,x,68),fill=(97,106,117,230),width=3)
  d.polygon([(x-35,70),(x+35,70),(x+54,103),(x-54,103)],fill=(38,47,56,255),outline=(185,148,85,255))
  d.ellipse((x-46,95,x+46,111),fill=(249,215,152,240))
 table=Image.open(out/('table'+str(i)+'.png')).convert('RGBA').resize((680,305),Image.Resampling.LANCZOS)
 # perspective-like tapered lower rails through a generated composited hero (not actual 3D).
 d.rounded_rectangle((162,338,738,391),radius=18,fill=(38,24,20,255),outline=(105,72,44,255),width=3)
 for x in (205,670):d.rounded_rectangle((x,365,x+30,466),radius=9,fill=(55,35,26,255))
 room.alpha_composite(table,(110,90))
 for x,y,k in [(410,220,8),(445,247,1),(482,205,3),(295,270,0)]:
  ball=Image.open(out/('ball'+str(k)+'.png')).resize((27,27),Image.Resampling.LANCZOS);room.alpha_composite(ball,(x,y))
 save(room,'arena'+str(i))

# Native 3D mesh assets: indexed triangles, explicit normals and UVs.
meshdir=out/'3d';meshdir.mkdir(exist_ok=True)
def write_boxes(name,boxes):
 lines=['o '+name];index=1
 for x,y,z,w,h,depth in boxes:
  a,b,c=x-w/2,y-h/2,z-depth/2;A,B,C=x+w/2,y+h/2,z+depth/2
  faces=[([(a,b,C),(A,b,C),(A,B,C),(a,B,C)],(0,0,1)), ([(A,b,c),(a,b,c),(a,B,c),(A,B,c)],(0,0,-1)), ([(A,b,C),(A,b,c),(A,B,c),(A,B,C)],(1,0,0)), ([(a,b,c),(a,b,C),(a,B,C),(a,B,c)],(-1,0,0)), ([(a,B,C),(A,B,C),(A,B,c),(a,B,c)],(0,1,0)), ([(a,b,c),(A,b,c),(A,b,C),(a,b,C)],(0,-1,0))]
  for vertices,norm in faces:
   for v,uv in zip(vertices,[(0,0),(1,0),(1,1),(0,1)]):
    lines.append('v %g %g %g'%v);lines.append('vt %g %g'%uv);lines.append('vn %g %g %g'%norm)
   ix=[str(i)+'/'+str(i)+'/'+str(i) for i in range(index,index+4)]
   lines.append('f '+' '.join([ix[0],ix[1],ix[2]]));lines.append('f '+' '.join([ix[0],ix[2],ix[3]]));index+=4
 (meshdir/(name+'.obj')).write_text('\n'.join(lines)+'\n')
write_boxes('base',[(0,-3,0,116,6,52)]+[(x,-16,z,7,26,7) for x in (-48,48) for z in (-18,18)])
write_boxes('felt',[(0,-.15,0,105,.3,43)])
write_boxes('rails_carom',[(0,1,23.8,116,2,4.4),(0,1,-23.8,116,2,4.4),(56,1,0,4,2,43),(-56,1,0,4,2,43)])
write_boxes('rails',[(x,1,z,47,2,4.4) for x in (-27,27) for z in (-23.8,23.8)]+[(x,1,0,4,2,36) for x in (-56,56)])
write_boxes('pockets',[(x,.02,z,5,.05,5) for x in (-52,0,52) for z in (-21.5,21.5)])
lines=['o ball'];lat,lon=16,24
for a in range(lat+1):
 phi=math.pi*a/lat
 for b in range(lon+1):
  theta=2*math.pi*b/lon;x=math.sin(phi)*math.cos(theta);y=math.cos(phi);z=math.sin(phi)*math.sin(theta)
  lines+=['v %.6f %.6f %.6f'%(1.2*x,1.2*y,1.2*z),'vt %.6f %.6f'%(b/lon,1-a/lat),'vn %.6f %.6f %.6f'%(x,y,z)]
for a in range(lat):
 for b in range(lon):
  k=a*(lon+1)+b+1; q=k+lon+1
  def f(i):return '%d/%d/%d'%(i,i,i)
  if a>0:lines.append('f '+' '.join(map(f,(k,k+1,q))))
  if a<lat-1:lines.append('f '+' '.join(map(f,(k+1,q+1,q))))
(meshdir/'sphere.obj').write_text('\n'.join(lines)+'\n')
def texture(name,c):
 im=Image.new('RGB',(64,64));pix=im.load()
 for y in range(64):
  for x in range(64):
   v=.78+.22*math.sin(math.pi*y/64)+.04*math.cos(x*.7);pix[x,y]=tuple(max(0,min(255,int(k*v))) for k in c)
 im.save(meshdir/(name+'.png'))
texture('wood',(110,66,33));texture('black',(8,9,10))
for i,c in enumerate([(25,102,78),(24,74,133),(105,34,61),(72,48,118),(128,87,39),(20,111,119),(42,117,54)]):texture('cloth'+str(i),c)
for i in range(16):
 c=palette[i if i<=8 else i-8];texture('b'+str(i),c)
 if i>=9:
  im=Image.open(meshdir/('b'+str(i)+'.png'));d=ImageDraw.Draw(im);d.rectangle((0,0,63,13),fill=(233,230,216));d.rectangle((0,50,63,63),fill=(233,230,216));im.save(meshdir/('b'+str(i)+'.png'))
for i in range(25):texture('s'+str(i),snooker.get(i,(178,20,28)))
for i,c in {0:(240,237,223),1:(246,199,24),3:(178,20,28)}.items():texture('c'+str(i),c)
