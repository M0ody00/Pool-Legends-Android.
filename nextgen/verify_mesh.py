"""Fail build on broken mesh geometry/UV references or missing material images."""
import math, pathlib, sys
from PIL import Image
p=pathlib.Path(sys.argv[1])
models=['base','felt','rails','rails_carom','pockets','sphere']
for name in models:
 path=p/(name+'.obj')
 counts={'v':0,'vt':0,'vn':0}; faces=[]
 for line in path.read_text().splitlines():
  a=line.split()
  if not a:continue
  if a[0] in counts:
   assert len(a)==(3 if a[0]=='vt' else 4),line
   assert all(math.isfinite(float(v)) for v in a[1:]),line
   counts[a[0]]+=1
  elif a[0]=='f':
   assert len(a)==4,line
   faces.append(a[1:])
 assert faces and all(counts.values()),name
 for face in faces:
  for token in face:
   ix=list(map(int,token.split('/')))
   assert len(ix)==3 and all(0<n<=counts[k] for n,k in zip(ix,('v','vt','vn'))),(name,token)
textures=['wood','black']+['cloth'+str(i) for i in range(7)]+['b'+str(i) for i in range(16)]+['s'+str(i) for i in range(25)]+['c'+str(i) for i in (0,1,3)]
for name in textures:
 with Image.open(p/(name+'.png')) as image:
  assert image.size==(64,64),name
  image.verify()
print('MESH_ASSET_VALIDATION_PASSED',len(models),len(textures))
