"""Require ordered actual gameplay events, not just successful shell exit."""
import re,sys,pathlib
patterns=[
 r"CLASSIC_IMPORT_OK cues=269 rooms=7",
 r"CUE_SELECTED 268\b",
 r"VENUE_PREVIEW 1\b",
 r"SCREEN_RENDERED 3\b",
 r"POWER_SET 1[0-9]\b",
 r"POWER_SET 8[0-9]\b",
 r"SPIN_OPEN\b",
 r"SPIN_SET [1-9][0-9] -[1-9][0-9]\b",
 r"SPIN_DONE\b",
 r"SHOT_PARAMS power=8[0-9] spin=[1-9][0-9],-[1-9][0-9]\b",
 r"SOUND_PLAY id=3 stream=[1-9][0-9]*\b",
]
def verify(log):
 pos=0
 for pattern in patterns:
  m=re.search(pattern,log[pos:])
  if m is None: raise SystemExit("Missing ordered gameplay evidence: "+pattern)
  pos+=m.end()
 for id in range(1,6):
  if not re.search(r"SOUND_LOADED "+str(id)+r"\b",log): raise SystemExit("Missing loaded sound "+str(id))
 if not re.search(r"MUSIC_STARTED 1\b",log): raise SystemExit("Missing room music start")
 print("ORDERED_GAMEPLAY_EVIDENCE_PASSED")
if __name__=="__main__":
 verify(pathlib.Path(sys.argv[1]).read_text())
