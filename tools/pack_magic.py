#!/usr/bin/env python3
"""Build a permanent, manifest-driven local equipment catalog.
Optional extension ZIPs must contain authorized assets and catalog.json.
No downloading, no source-app code, no guessed official stats.
"""
import hashlib,json,os,pathlib,re,sys,zipfile,struct
SOURCE_SHA256='4ef464911117b141b226df3fbcb67cfde18d1ae3ab35bb0e51e78b389b9f9ce3'
ITEMS=[
 ('cue','beginner','Beginner Cue','Table_Begginer_Cue-ipadhd.png',(895,27),None),
 ('cue','standard','Standard Cue','Table_Standard_Cue-ipadhd.png',(897,30),None),
 ('table','london','London','singletableLondon-ipadhd.png',(1771,980),[66,67,1702,911]),
 ('table','golden','Golden Shot','singletableGoldenShot-ipadhd.png',(1773,979),[67,65,1703,909]),
 ('table','lucky','Lucky Shot','singletableLuckyShot-ipadhd.png',(1773,983),[66,67,1704,912]),
]
def digest(data):return hashlib.sha256(data).hexdigest()
def file_hash(path):
 with open(path,'rb') as f:return hashlib.file_digest(f,'sha256').hexdigest()
def image_dimensions(data):
 if data.startswith(b'\x89PNG\r\n\x1a\n') and len(data)>=24 and data[12:16]==b'IHDR':return (*struct.unpack('>II',data[16:24]),'png')
 if len(data)>=30 and data[:4]==b'RIFF' and data[8:12]==b'WEBP':
  if data[12:16]==b'VP8X':return (int.from_bytes(data[24:27],'little')+1,int.from_bytes(data[27:30],'little')+1,'webp')
  if data[12:16]==b'VP8L' and data[20]==0x2f:
   v=int.from_bytes(data[21:25],'little');return ((v&16383)+1,((v>>14)&16383)+1,'webp')
  if data[12:16]==b'VP8 ' and data[23:26]==b'\x9d\x01\x2a':return (int.from_bytes(data[26:28],'little')&16383,int.from_bytes(data[28:30],'little')&16383,'webp')
 raise ValueError('Unsupported image header')
def add(rows,payload,ids,row,data):
 if row.get('seasonal',False):return
 kind=row['kind']; ident=row['id'];name=row['name']
 if kind not in ('cue','table') or not re.fullmatch('[a-z0-9_-]{1,80}',ident) or not isinstance(name,str) or not 1<=len(name)<=100:raise ValueError('Invalid metadata')
 if ident in ids:raise ValueError('Duplicate ID: '+ident)
 if not row.get('rights_reference'):raise ValueError('Missing rights reference')
 w,h,ext=image_dimensions(data)
 if not (1<=w<=4096 and 1<=h<=4096 and w*h<=8388608 and len(data)<=16*1024*1024):raise ValueError('Image exceeds limits')
 if (w,h)!=(row['width'],row['height']) or digest(data)!=row['sha256']:raise ValueError('Image dimensions or checksum mismatch')
 if kind=='cue' and w<=h*4:raise ValueError('Cue must be horizontal, full length')
 stats=row.get('official_stats')
 if stats is not None:
  if kind!='cue' or set(stats)!={'force','aim','spin','time'} or any(type(v)!=int or not 0<=v<=10 for v in stats.values()) or not row.get('stats_source'):raise ValueError('Unverified or invalid stats')
 if kind=='table':
  p=row['pockets']
  if len(p)!=4 or not (0<=p[0]<p[2]<=w and 0<=p[1]<p[3]<=h):raise ValueError('Invalid pocket coordinates')
 target='assets/magic/'+('cues/' if kind=='cue' else 'tables/')+ident+'.'+ext
 if target in payload:raise ValueError('Duplicate path')
 if any(r['sha256']==row['sha256'] for r in rows):raise ValueError('Duplicate image bytes')
 ids.add(ident);payload[target]=data;rows.append({**row,'path':target,'unlocked':True,'seasonal':False})
def main(source,output):
 if file_hash(source)!=SOURCE_SHA256:raise ValueError('Wrong source APK')
 rows=[];payload={};ids=set()
 with zipfile.ZipFile(source) as z:
  for kind,ident,name,filename,(w,h),p in ITEMS:
   origin='assets/unpack/'+filename;data=z.read(origin)
   add(rows,payload,ids,dict(kind=kind,id=ident,name=name,source=origin,width=w,height=h,sha256=digest(data),official_stats=None,pockets=p,rights_reference='User-supplied local source; redistribution rights not independently verified'),data)
 for extension in filter(None,os.environ.get('MAGIC_EXTENSION_PACKS','').split(os.pathsep)):
  with zipfile.ZipFile(extension) as z:
   if z.getinfo('catalog.json').file_size>4*1024*1024:raise ValueError('Catalog too large')
   for row in json.loads(z.read('catalog.json'))['items']:
    if row.get('seasonal',False):continue
    path=row['path']
    if not re.fullmatch(r'(cues|tables)/[a-z0-9_-]+\.(webp|png)',path) or z.getinfo(path).file_size>16*1024*1024:raise ValueError('Unsafe extension path')
    add(rows,payload,ids,row,z.read(path))
 catalog=json.dumps(dict(schema_version=2,source_sha256=SOURCE_SHA256,completeness='verified subset plus supplied authorized extensions',items=rows),indent=2).encode()
 if len(catalog)>4*1024*1024:raise ValueError('Catalog too large')
 payload['assets/magic/catalog.json']=catalog
 output=pathlib.Path(output);output.parent.mkdir(parents=True,exist_ok=True)
 with zipfile.ZipFile(output,'a' if output.exists() else 'w',compression=zipfile.ZIP_DEFLATED) as z:
  if set(payload)&set(z.namelist()):raise ValueError('Magic entries already present')
  for n,data in payload.items():z.writestr(n,data)
 with zipfile.ZipFile(output) as z:
  for n,data in payload.items():assert z.read(n)==data
 print(f'MAGIC_PACK_OK cues={sum(r["kind"]=="cue" for r in rows)} tables={sum(r["kind"]=="table" for r in rows)}')
if __name__=='__main__':main(*sys.argv[1:])
