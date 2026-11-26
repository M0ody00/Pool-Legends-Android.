import re,sys,pathlib
log=pathlib.Path(sys.argv[1]).read_text()
patterns=[r"CLASSIC_IMPORT_OK cues=269 rooms=7",r"CUE_SELECTED 0\b",r"FAVORITE 0 true",r"CUE_SELECTED 1\b",r"VENUE_PREVIEW 1\b",r"SCREEN_RENDERED 3\b",r"SPIN_OPEN",r"SPIN_SET [1-9][0-9] -[1-9][0-9]",r"SPIN_DONE",r"CUES_OPEN true",r"CUE_SELECTED 2\b",r"SHOT_PARAMS power=[6-9][0-9] spin=[1-9][0-9],-[1-9][0-9]",r"SOUND_PLAY id=3 stream=[1-9][0-9]*",r"PULL_RELEASE"]
pos=0
for pattern in patterns:
 m=re.search(pattern,log[pos:])
 if not m: raise SystemExit("Missing ordered gameplay evidence: "+pattern)
 pos+=m.end()
for i in range(1,6):
 if not re.search(r"SOUND_LOADED "+str(i)+r"\b",log): raise SystemExit("Missing sound "+str(i))
if not re.search(r"MUSIC_STARTED 1\b",log): raise SystemExit("Missing room music")
print("ORDERED_GAMEPLAY_EVIDENCE_PASSED")
