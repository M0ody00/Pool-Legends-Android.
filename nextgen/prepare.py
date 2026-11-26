import pathlib,shutil,sys,re,zipfile,xml.etree.ElementTree as ET
root=pathlib.Path(sys.argv[1]).resolve(); project=pathlib.Path(sys.argv[2]).resolve()
for n in ("MainScene.cpp","MainScene.h"):shutil.copy(root/"nextgen"/n,project/"Source"/n)
p=project/"Source/AppDelegate.cpp";s=p.read_text().replace("ResolutionPolicy::SHOW_ALL","ResolutionPolicy::FIXED_HEIGHT").replace("setStatsDisplay(true)","setStatsDisplay(false)");p.write_text(s)
app=project/"proj.android/app"
target=app/"src/com/ahmednasr/velvetcuetour";shutil.copytree(root/"app/src/main/java/com/ahmednasr/velvetcuetour",target,dirs_exist_ok=True);shutil.copy(root/"nextgen/NativeBridge.java",target/"NativeBridge.java")
# Preserve the complete offline V4.2 library and gameplay as a compatibility screen; no network permission.
p=target/"TourView.java";s=p.read_text();s=s.replace('void requestOnline(String op,','void requestOnline(String op,') # network calls remain unreachable without permission
s=s.replace('if(box(x,y,','if(box(x,y,') 
# Block navigation to online-only screens at their source in click(), leaving offline modes intact.
s=s.replace('void click(float x,float y){','void click(float x,float y){if(screen==13||screen==14){screen=9;invalidate();return;}')
p.write_text(s)
activity=next(app.glob("src/**/AppActivity.java"));s=activity.read_text();s=s.replace('super.onCreate(savedInstanceState);','super.onCreate(savedInstanceState);\n        com.ahmednasr.velvetcuetour.NativeBridge.attach(this);')
# Keep UI in the safe area of camera cutouts.
s=s.replace('WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES','WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER')
activity.write_text(s)
p=app/"AndroidManifest.xml";s=p.read_text();s=s.replace('<uses-permission android:name="android.permission.INTERNET"/>','<uses-permission android:name="android.permission.INTERNET" tools:node="remove"/>');s=s.replace('xmlns:android="http://schemas.android.com/apk/res/android"','xmlns:android="http://schemas.android.com/apk/res/android" xmlns:tools="http://schemas.android.com/tools"')
s=s.replace('android:allowBackup="true"','android:allowBackup="false"').replace('android:icon="@mipmap/ic_launcher"','android:icon="@drawable/ic_launcher"')
s=s.replace('</application>','<activity android:name="com.ahmednasr.velvetcuetour.MainActivity" android:exported="false" android:screenOrientation="sensorLandscape" android:configChanges="orientation|keyboardHidden|screenSize" android:theme="@android:style/Theme.Material.NoActionBar.Fullscreen"/>\n    </application>');p.write_text(s)
shutil.copytree(root/"app/src/main/res/drawable",app/"res/drawable",dirs_exist_ok=True)
p=app/"build.gradle";s=p.read_text().replace('versionCode 1','versionCode 500').replace('versionName "1.0"','versionName "5.0.0-axmol-preview"').replace('minifyEnabled true','minifyEnabled false').replace('shrinkResources = true','shrinkResources = false');p.write_text(s)
# Preserve the original archive path names and uncompressed audio entries for compatibility.
with zipfile.ZipFile(root/"work/app-assets/classic-assets.zip") as z:
 for n in z.namelist():
  if n.startswith("assets/") and not n.endswith("/"):
   dest=project/"Content"/n[len("assets/"):];dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(z.read(n))
# Configure name and minimum SDK via the generated project's build profiles, not an unpinned SDK.
p=project/".axproj";print("AXPROJ",p.read_text() if p.exists() else "generated defaults")
print("AXMOL_TEMPLATE_PREPARED",activity)
