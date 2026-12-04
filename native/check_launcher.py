import sys, re
from pathlib import Path

lines = Path(sys.argv[1]).read_text().splitlines()
elements = []
stack = []
for line in lines:
    m = re.match(r"^(\s*)E:\s+([^\s(]+)", line)
    if m:
        indent = len(m.group(1))
        while stack and stack[-1]["indent"] >= indent:
            stack.pop()
        node = {"tag":m.group(2),"indent":indent,"attrs":[],"children":[]}
        if stack: stack[-1]["children"].append(node)
        stack.append(node)
        elements.append(node)
    elif stack and re.match(r"^\s*A:", line):
        stack[-1]["attrs"].append(line)

def attr(node, name):
    return next((s for s in node["attrs"] if re.search(r"(?:android:)?" + re.escape(name) + r"(?:\(|=)",s)), "")
def quoted(s):
    m = re.search(r'="([^"]+)"',s)
    return m.group(1) if m else ""
def normalize(name):
    pkg="com.ahmednasr.poollegends.classic"
    return pkg+name if name.startswith(".") else (pkg+"."+name if "." not in name else name)
package = quoted(attr(next(n for n in elements if n["tag"] == "manifest"), "package"))
providers = {quoted(attr(n, "name")): quoted(attr(n, "authorities")) for n in elements if n["tag"] == "provider"}
assert providers["androidx.core.content.FileProvider"] == package + ".fileprovider", providers
assert providers["androidx.startup.InitializationProvider"] == package + ".androidx-startup", providers
assert len(set(providers.values())) == len(providers), providers
activities={normalize(quoted(attr(n,"name"))) for n in elements if n["tag"]=="activity"}
for node in elements:
    if node["tag"] not in ("activity","activity-alias"): continue
    exported=attr(node,"exported")
    if not re.search(r"(?:0xffffffff|0x00000001|0x1\b|true)",exported,re.I): continue
    if node["tag"]=="activity-alias" and normalize(quoted(attr(node,"targetActivity"))) not in activities: continue
    for filt in node["children"]:
        if filt["tag"]!="intent-filter": continue
        actions={quoted(attr(n,"name")) for n in filt["children"] if n["tag"]=="action"}
        categories={quoted(attr(n,"name")) for n in filt["children"] if n["tag"]=="category"}
        if "android.intent.action.MAIN" in actions and "android.intent.category.LAUNCHER" in categories:
            print("LAUNCHER_MANIFEST_PASSED:",quoted(attr(node,"name")))
            sys.exit(0)
raise SystemExit("No exported MAIN/LAUNCHER activity or valid activity-alias in manifest")
