import pathlib,zipfile,hashlib,sys,json,re,io,wave
from normalize_classic_audio import SOUNDS
from build_mode import ABIS
def validate(p,abis=ABIS):
 with zipfile.ZipFile(p) as z:
  assert z.testzip() is None,'ZIP CRC failure'
  names=z.namelist();n=set(names)
  assert len(names)==len(n),'duplicate ZIP entries'
  assert {'AndroidManifest.xml','classes.dex','assets/asset-manifest.json','assets/elite/table0.png','assets/elite/ball8.png','assets/elite/3d/sphere.obj'}<=n,'missing core payload'
  assert {x.split('/')[1] for x in n if x.startswith('lib/') and x.endswith('/libCueNext.so')}==set(abis),'ABI mismatch'
  for abi in abis:
   assert any(x.startswith('lib/'+abi+'/') and x.endswith('/libCueNext.so') for x in n),abi+' game library missing'
  m=json.loads(z.read('assets/asset-manifest.json'))
  assert m['count']==1960 and len(m['entries'])==1960
  assert m['source_sha256']=='9deef520defe2acb360fe33f89aabf56a38f22b61c776d103c4a11047307e193'
  assert all(k.startswith('assets/') and k in n and hashlib.sha256(z.read(k)).hexdigest()==v for k,v in m['entries'].items()),'legacy asset hash mismatch'
  assert all(z.getinfo(k).compress_type==zipfile.ZIP_STORED for k in m['entries'] if k.endswith('.mp3')),'MP3 compression breaks legacy playback'
  assert len([k for k in n if re.fullmatch(r'assets/elite/cues/\d+\.png',k)])==269,'cue sprites missing'
  parts='backgroundBlur cloth tableHorizontal tableHorizontalBottom tableVertical tableVerticalRight tableCorner tableCornerTopRight tableCornerBottomLeft tableCornerBottomRight cushion01 cushion02 cushion03 cushion04 cushion05 cushion06 pocketOutline01 pocketOutline02 pocketOutline03 pocketOutline04 pocketOutline05 pocketOutline06 pocket'.split()
  room=json.loads(z.read('assets/classic/rooms/manifest.json'))
  assert set(room)=={str(i)+'/'+p+'.png' for i in range(7) for p in parts},'classic room frame inventory mismatch'
  assert all(hashlib.sha256(z.read('assets/classic/rooms/'+k)).hexdigest()==v for k,v in room.items()),'classic room frame hashes differ'
  tables=json.loads(z.read('assets/classic/tables/manifest.json'))
  assert set(tables)=={f'room{i}_{mode}.png' for i in range(7) for mode in (8,6,3)},'classic table inventory mismatch'
  assert all(hashlib.sha256(z.read('assets/classic/tables/'+k)).hexdigest()==v for k,v in tables.items()),'classic table hashes differ'
  ui=json.loads(z.read('assets/classic/ui/manifest.json'))
  assert len(ui)==19 and all(hashlib.sha256(z.read('assets/classic/ui/'+k)).hexdigest()==v for k,v in ui.items()),'classic UI asset hash mismatch'
  audio=json.loads(z.read('assets/classic/audio/manifest.json'))
  assert set(audio)==set(SOUNDS),'original effect inventory mismatch'
  for name,entry in audio.items():
   source='assets/Sounds and Music/Sounds/'+name+'.mp3'
   data=z.read('assets/classic/audio/'+name+'.wav')
   assert entry['source_sha256']==m['entries'][source],'effect source provenance mismatch'
   assert hashlib.sha256(data).hexdigest()==entry['pcm_sha256'],'PCM hash mismatch'
   with wave.open(io.BytesIO(data),'rb') as w:
    assert w.getcomptype()=='NONE' and w.getsampwidth()==2 and w.getnchannels() in (1,2)
    assert 8000<=w.getframerate()<=48000 and 0<w.getnframes()<=w.getframerate()*30
    assert len(w.readframes(w.getnframes()))==w.getnframes()*w.getnchannels()*2
 print('AXMOL_NATIVE_ABI_AND_LEGACY_ASSETS_VERIFIED')
if __name__=='__main__':validate(pathlib.Path(sys.argv[1]))
