import math,random,struct,wave
from pathlib import Path
out=Path("app/src/main/res/raw");out.mkdir(parents=True,exist_ok=True)
SR=22050
def write(name,samples):
 with wave.open(str(out/(name+".wav")),"wb") as f:
  f.setparams((1,2,SR,0,"NONE","not compressed"))
  f.writeframes(b"".join(struct.pack("<h",int(max(-1,min(1,v))*30000)) for v in samples))
rng=random.Random(71)
write("hit",[.52*(math.sin(2*math.pi*1350*i/SR)+.35*rng.uniform(-1,1))*math.exp(-i/(SR*.019)) for i in range(int(.13*SR))])
write("pot",[.65*(math.sin(2*math.pi*120*i/SR)+.3*math.sin(2*math.pi*245*i/SR))*math.exp(-i/(SR*.065)) for i in range(int(.23*SR))])
# Original ambient composition, synthesized from an independent note sequence.
duration=16;notes=[48,55,60,63,46,53,58,62,44,51,56,60,43,50,55,59]
samples=[]
for i in range(SR*duration):
 t=i/SR;step=int(t)%16;frac=t%1;freq=440*2**((notes[step]-69)/12)
 env=min(1,frac/.04)*math.exp(-frac*2.8);root=440*2**((notes[(step//4)*4]-12-69)/12)
 v=.15*env*(math.sin(2*math.pi*freq*t)+.25*math.sin(4*math.pi*freq*t))+.05*math.sin(2*math.pi*root*t)*math.sin(math.pi*(t%4)/4)**2
 samples.append(v*min(1,t/.05,(duration-t)/.05))
write("theme",samples)
