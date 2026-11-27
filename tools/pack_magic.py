#!/usr/bin/env python3
"""Pack verified local assets from the exact supplied source, before APK signing."""
import hashlib, json, pathlib, sys, zipfile
SOURCE_SHA256 = '4ef464911117b141b226df3fbcb67cfde18d1ae3ab35bb0e51e78b389b9f9ce3'
ITEMS = [
 ('cue','Beginner Cue','Table_Begginer_Cue-ipadhd.png','cues/beginner.webp',(895,27)),
 ('cue','Standard Cue','Table_Standard_Cue-ipadhd.png','cues/standard.webp',(897,30)),
 ('table','London','singletableLondon-ipadhd.png','tables/london.webp',(1771,980)),
 ('table','Golden Shot','singletableGoldenShot-ipadhd.png','tables/golden.webp',(1773,979)),
 ('table','Lucky Shot','singletableLuckyShot-ipadhd.png','tables/lucky.webp',(1773,983)),
]
def digest(data): return hashlib.sha256(data).hexdigest()
def file_hash(path):
 with open(path,'rb') as f: return hashlib.file_digest(f,'sha256').hexdigest()
def main(source, output):
 if file_hash(source) != SOURCE_SHA256: raise ValueError('Source APK SHA-256 mismatch')
 payload={}; rows=[]
 with zipfile.ZipFile(source) as z:
  for kind,name,filename,path,dimensions in ITEMS:
   origin='assets/unpack/'+filename; target='assets/magic/'+path; data=z.read(origin)
   if data[:4]!=b'RIFF' or data[8:16]!=b'WEBPVP8X' or (int.from_bytes(data[24:27],'little')+1,int.from_bytes(data[27:30],'little')+1)!=dimensions: raise ValueError('Invalid WebP: '+origin)
   payload[target]=data; rows.append(dict(kind=kind,name=name,source=origin,path=target,width=dimensions[0],height=dimensions[1],sha256=digest(data),official_stats=None))
 payload['assets/magic/catalog.json']=json.dumps(dict(source_sha256=SOURCE_SHA256,completeness='verified subset only',items=rows),indent=2).encode()
 output=pathlib.Path(output); output.parent.mkdir(parents=True,exist_ok=True)
 with zipfile.ZipFile(output,'a' if output.exists() else 'w',compression=zipfile.ZIP_DEFLATED) as z:
  if any(n in z.namelist() for n in payload): raise ValueError('Magic entries already present')
  for n,data in payload.items(): z.writestr(n,data)
 with zipfile.ZipFile(output) as z:
  for n,data in payload.items(): assert z.read(n)==data
 print('MAGIC_PACK_OK items=5 entries=6; byte-identical WebP assets; official stats unavailable')
if __name__=='__main__': main(*sys.argv[1:])
