import re
import subprocess
import time
from xml.etree import ElementTree as ET

def adb(*args, check=True):
    return subprocess.run(["adb",*args],capture_output=True,text=True,check=check).stdout.strip()

def screen():
    adb("shell","uiautomator","dump","/sdcard/window.xml")
    xml=adb("shell","cat","/sdcard/window.xml")
    return ET.fromstring(xml)

def press(labels):
    tree=screen()
    for node in tree.iter("node"):
        values=[node.get("text","").lower(),node.get("content-desc","").lower()]
        if any(v in labels for v in values):
            x,y,x2,y2=map(int,re.findall(r'\d+',node.get("bounds")))
            if x2>x and y2>y:
                adb("shell","input","tap",str((x+x2)//2),str((y+y2)//2));return True
    print("Visible:",[n.get("text") for n in tree.iter("node") if n.get("text")],flush=True)
    return False

adb("push","verified/Pool-Room-1.0.apk","/sdcard/Download/Pool-Room-1.0.apk")
adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file:///sdcard/Download/Pool-Room-1.0.apk")
for pkg in ["com.android.documentsui","com.google.android.documentsui","com.android.providers.downloads.ui"]:
    adb("shell","appops","set",pkg,"REQUEST_INSTALL_PACKAGES","allow",check=False)
print(adb("shell","am","start","-a","android.intent.action.VIEW","-d","content://com.android.externalstorage.documents/document/primary%3ADownload","-t","vnd.android.document/directory"),flush=True)
for _ in range(8):
    time.sleep(1)
    if press({"pool-room-1.0.apk","pool-room-1.0"}):break
else: raise RuntimeError("Could not open APK in Files")
confirmed=False
for _ in range(15):
    time.sleep(1)
    if adb("shell","pm","path","eg.ahmednasr.poolroom",check=False).startswith("package:"):break
    if press({"install"}): confirmed=True
    elif press({"allow from this source"}):
        adb("shell","input","keyevent","KEYCODE_BACK")
    else: press({"continue","allow","just once","package installer","settings","ok"})
else: raise RuntimeError("Package installer did not finish")
assert confirmed, "Missing install confirmation"
print("FILES_INSTALL_CONFIRMED",flush=True)
print(adb("shell","am","start","-W","-n","eg.ahmednasr.poolroom/eg.ahmednasr.pool.TableActivity"))
