"""Fingerprint changes requiring fresh project generation. Local build tree only."""
import hashlib,json,pathlib,subprocess,sys
from build_mode import MODE
root=pathlib.Path(sys.argv[1]).resolve();project=pathlib.Path(sys.argv[2]).resolve();action=sys.argv[3]
dynamic={"nextgen/MainScene.cpp","nextgen/MainScene.h","nextgen/RuntimeTuning.h","nextgen/NativeBridge.java"}
tracked=subprocess.check_output(["git","-C",str(root),"ls-files","-z","app","nextgen","tools"],text=True).split("\0")
files=[x for x in tracked if x and x not in dynamic and not x.endswith((".md",".properties")) and not x.startswith("nextgen/test_") and x not in ("nextgen/smoke.sh","nextgen/dev_smoke.sh")]
fingerprint={x:hashlib.sha256((root/x).read_bytes()).hexdigest() for x in sorted(files)}
state={"mode":MODE,"root":str(root),"engine":"41aae3f0b83876cea626ac7d2bc0d792c8e8f1b5","fingerprint":fingerprint}
p=project/".rapid-build-state.json"
if action=="write":p.write_text(json.dumps(state,sort_keys=True))
elif action=="check":
 if not p.is_file() or json.loads(p.read_text())!=state:raise SystemExit("Project inputs changed or build mode differs: use fresh full build")
else:raise SystemExit("Unknown action")
print("LOCAL_BUILD_STATE_"+action.upper()+"_OK")
