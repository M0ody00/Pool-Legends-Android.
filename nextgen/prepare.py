import pathlib,shutil,sys,re,zipfile,os,hashlib,xml.etree.ElementTree as ET
from build_mode import DEV,VERSION_CODE,VERSION_NAME
root=pathlib.Path(sys.argv[1]).resolve(); project=pathlib.Path(sys.argv[2]).resolve()
for n in ("MainScene.cpp","MainScene.h","RuntimeTuning.h"):shutil.copy(root/"nextgen"/n,project/"Source"/n)
(project/"Source/BuildFlavor.h").write_text("#pragma once\n#define POOL_DEV_BUILD "+str(int(DEV))+"\n")
p=project/"CMakeLists.txt";s=p.read_text()
if os.environ.get("CMAKE_CXX_COMPILER_LAUNCHER"):
 launcher=os.environ["CMAKE_CXX_COMPILER_LAUNCHER"].replace("\\","/")
 s=re.sub(r'(cmake_minimum_required\([^\n]+\))',lambda m:m[0]+'\nset(CMAKE_C_COMPILER_LAUNCHER "'+launcher+'")\nset(CMAKE_CXX_COMPILER_LAUNCHER "'+launcher+'")',s,count=1)
 if "set(CMAKE_CXX_COMPILER_LAUNCHER" not in s:raise RuntimeError("Cannot configure native compiler cache")
 p.write_text(s)
p=project/"Source/AppDelegate.cpp";s=p.read_text().replace("ResolutionPolicy::SHOW_ALL","ResolutionPolicy::FIXED_HEIGHT").replace("setStatsDisplay(true)","setStatsDisplay(false)");p.write_text(s)
app=project/"proj.android/app"
target=app/"src/com/ahmednasr/velvetcuetour";shutil.copytree(root/"app/src/main/java/com/ahmednasr/velvetcuetour",target,dirs_exist_ok=True);shutil.copy(root/"nextgen/NativeBridge.java",target/"NativeBridge.java");shutil.copy(root/"nextgen/ClassicModeRules.java",target/"ClassicModeRules.java")
# Preserve the complete offline V4.2 library and gameplay as a compatibility screen; no network permission.
p=target/"TourView.java";s=p.read_text(); # network calls remain unreachable without permission
 
# Block navigation to online-only screens at their source in click(), leaving offline modes intact.
s=s.replace('void click(float x,float y){','void click(float x,float y){if(screen==13||screen==14){screen=9;invalidate();return;}')
s=s.replace('btn(c,1010,21,240,50,"ONLINE",true);','')
s=s.replace('if(box(x,y,1010,21,240,50)){screen=13;return;}','')

p.write_text(s)
# Compatibility screens remain available until their native equivalent passes parity.
p=target/"MainActivity.java";s=p.read_text()
needle="game=new TourView(this,a);setContentView(game);"
assert needle in s
s=s.replace(needle,"game=new TourView(this,a);int initial=getIntent().getIntExtra(\"classicStartScreen\",0);if(initial==6||initial==7||initial==8||initial==9||initial==4||initial==5||initial==15||initial==16||initial==17)game.screen=initial;else if(initial==19)game.startWorld(9,0);setContentView(game);")
s=s.replace("dead=true;if(game!=null)game.close();","dead=true;NativeBridge.classicClosed();if(game!=null)game.close();");p.write_text(s)
activity=next(app.glob("src/**/AppActivity.java"));s=activity.read_text();s=s.replace('super.onCreate(savedInstanceState);','super.onCreate(savedInstanceState);\n        com.ahmednasr.velvetcuetour.NativeBridge.attach(this);')
# Keep UI in the safe area of camera cutouts.
s=s.replace('WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES','WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER')
# Report actual surface bounds for UI automation, including display cutouts and insets.
s=s.replace('super.onCreate(savedInstanceState);','super.onCreate(savedInstanceState);\n        final android.view.View gameView = getGLSurfaceView();\n        if (gameView != null) {\n            gameView.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)-> {\n                int[] loc=new int[2]; v.getLocationOnScreen(loc);\n                android.util.Log.i("AXCUE","AXMOL_SURFACE "+loc[0]+" "+loc[1]+" "+v.getWidth()+" "+v.getHeight());\n            });\n        }')
activity.write_text(s)
p=app/"AndroidManifest.xml";s=p.read_text();s=s.replace('<uses-permission android:name="android.permission.INTERNET"/>','<uses-permission android:name="android.permission.INTERNET" tools:node="remove"/>');s=s.replace('xmlns:android="http://schemas.android.com/apk/res/android"','xmlns:android="http://schemas.android.com/apk/res/android" xmlns:tools="http://schemas.android.com/tools"')
s=s.replace('android:installLocation="auto"','android:installLocation="internalOnly"').replace('android:allowBackup="true"','android:allowBackup="false"').replace('android:icon="@mipmap/ic_launcher"','android:icon="@drawable/ic_launcher"')
s=s.replace('</application>','<activity android:name="com.ahmednasr.velvetcuetour.MainActivity" android:exported="false" android:screenOrientation="sensorLandscape" android:configChanges="orientation|keyboardHidden|screenSize" android:theme="@android:style/Theme.Material.NoActionBar.Fullscreen"/>\n    </application>');p.write_text(s)
shutil.copytree(root/"app/src/main/res/drawable",app/"res/drawable",dirs_exist_ok=True)
p=app/"build.gradle";s=p.read_text().replace('versionCode 1','versionCode '+str(VERSION_CODE)).replace('versionName "1.0"','versionName "'+VERSION_NAME+'"').replace('minifyEnabled true','minifyEnabled false').replace('shrinkResources = true','shrinkResources = false')
# Sideload preview: retain compile SDK 36 but avoid Android 15's enforced edge-to-edge until the UI is fully inset-aware.
s=s.replace('targetSdkVersion targetSdk','targetSdkVersion 34')
p.write_text(s)
# Preserve the original archive path names and uncompressed audio entries for compatibility.
with zipfile.ZipFile(root/"work/app-assets/classic-assets.zip") as z:
 for n in z.namelist():
  if n.startswith("assets/") and not n.endswith("/"):
   dest=project/"Content"/n[len("assets/"):];dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(z.read(n))
 # Copy the metadata stored at the archive root into APK assets.
 (project/"Content"/"asset-manifest.json").write_bytes(z.read("asset-manifest.json"))
import subprocess
subprocess.run([sys.executable,str(root/"nextgen/extract_classic_rooms.py"),str(root),str(project/"Content")],check=True)
subprocess.run([sys.executable,str(root/"nextgen/compose_classic_tables.py"),str(root),str(project/"Content")],check=True)
subprocess.run([sys.executable,str(root/"nextgen/prepare_classic_ui.py"),str(project/"Content")],check=True)
subprocess.run([sys.executable,str(root/"nextgen/normalize_classic_audio.py"),str(project/"Content")],check=True)
from PIL import Image, __version__ as pillow_version
import json
cache_key=hashlib.sha256(b"cue-original-alpha14-rotate270-v1"+pillow_version.encode()+b"9deef520defe2acb360fe33f89aabf56a38f22b61c776d103c4a11047307e193").hexdigest()
cache=root/"work/generated/cue"/cache_key
def cue_hashes():
 return {str(f.relative_to(cache)):hashlib.sha256(f.read_bytes()).hexdigest() for f in sorted(cache.rglob("*")) if f.is_file() and f.name!="manifest.json"}
try: cache_ok=json.loads((cache/"manifest.json").read_text())==cue_hashes() and len(list((cache/"cues").glob("*.png")))==269 and (cache/"CueCatalog.h").is_file()
except (OSError,ValueError):cache_ok=False
if not cache_ok:
 if cache.exists():shutil.rmtree(cache)
 cache.mkdir(parents=True)
 cues=sorted((project/"Content/Graphics/hd").glob("cue_*.png"))
 basic=next(p for p in cues if p.name=="cue_basic.png");cues.remove(basic);cues.insert(0,basic)
 assert len(cues)==269
 dest=cache/"cues";dest.mkdir(parents=True,exist_ok=True)
 names=[];aspect=[]
 for i,p in enumerate(cues):
  im=Image.open(p).convert("RGBA");box=im.getchannel("A").point(lambda a:255 if a>14 else 0).getbbox()
  if box:im=im.crop(box)
  im=im.transpose(Image.Transpose.ROTATE_270) # retain original full-resolution pixels
  im.save(dest/(str(i)+".png"),optimize=True)
  names.append(re.sub(r"([a-z0-9])([A-Z])",r"\1 \2",p.stem[4:]));aspect.append(im.height/im.width)
 (cache/"CueCatalog.h").write_text("#pragma once\nstatic constexpr const char* cueNames[]={"+",".join(json.dumps(n) for n in names)+"};\nstatic constexpr float cueAspect[]={"+",".join("%.7ff"%n for n in aspect)+"};\n")
 (cache/"manifest.json").write_text(json.dumps(cue_hashes(),sort_keys=True))
 print("CUE_CACHE_MISS",cache_key)
else:print("CUE_CACHE_HIT",cache_key)
shutil.copytree(cache/"cues",project/"Content/elite/cues",dirs_exist_ok=True)
shutil.copy(cache/"CueCatalog.h",project/"Source/CueCatalog.h")
# Configure name and minimum SDK via the generated project's build profiles, not an unpinned SDK.
p=project/".axproj";print("AXPROJ",p.read_text() if p.exists() else "generated defaults")
print("AXMOL_TEMPLATE_PREPARED",activity)
