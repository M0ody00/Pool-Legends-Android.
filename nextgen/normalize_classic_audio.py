"""Decode original effects by file contents, not their misleading .mp3 suffix.
Original assets stay byte-identical. Native Axmol reads only verified PCM derivatives.
"""
import pathlib,subprocess,sys,hashlib,json,wave
SOUNDS="ballHit cardFlip coinsAdded correctCard cushionHit dailySpin ejectingStacks lineDrop placingBall pocketFall pocketHit reelStop stackHit stackRoll strike wheelPrize wrongCard".split()
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def validate(p):
 with wave.open(str(p),"rb") as w:
  assert w.getcomptype()=="NONE" and w.getsampwidth()==2
  assert w.getnchannels() in (1,2) and 8000<=w.getframerate()<=48000
  assert 0<w.getnframes()<=w.getframerate()*30
  assert len(w.readframes(w.getnframes()))==w.getnframes()*w.getnchannels()*2
def main(content):
 content=pathlib.Path(content);source=content/"Sounds and Music/Sounds";out=content/"classic/audio";out.mkdir(parents=True,exist_ok=True)
 manifest={}
 for name in SOUNDS:
  src=source/(name+".mp3");dest=out/(name+".wav")
  subprocess.run(["ffmpeg","-nostdin","-v","error","-xerror","-y","-i",str(src),"-map","0:a:0","-vn","-c:a","pcm_s16le","-map_metadata","-1",str(dest)],check=True)
  validate(dest)
  manifest[name]={"source_sha256":sha(src),"pcm_sha256":sha(dest)}
  print("CLASSIC_PCM_VERIFIED",name,flush=True)
 (out/"manifest.json").write_text(json.dumps(manifest,sort_keys=True))
 print("CLASSIC_EFFECTS_NORMALIZED",len(manifest))
if __name__=="__main__":main(sys.argv[1])
