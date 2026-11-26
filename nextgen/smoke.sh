#!/usr/bin/env bash
set -euo pipefail
PKG="${AXMOL_PACKAGE:-com.ahmednasr.cuetour.nextgen}"
trap 'adb logcat -d > /tmp/axmol-device.log; adb exec-out screencap -p > /tmp/axmol-final.png; adb shell dumpsys window > /tmp/axmol-windows.txt; adb logcat -d -s AXCUE:V AndroidRuntime:E | tail -150' EXIT
# Android 15 shows a first-run immersive confirmation that captures all touches.
# Suppress this emulator-only system tutorial; never bypass an in-game check.
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard || true
adb install build/*.apk
adb logcat -c
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1
wait_event(){ for i in $(seq 1 "${2:-60}"); do if adb logcat -d -s AXCUE:I | grep -F "$1" >/dev/null; then echo "PASS $1"; return; fi; sleep 1; done; echo "Missing $1"; exit 1; }
wait_event AXMOL_SCENE_READY
wait_event AXMOL_SURFACE
# If the system tutorial still appears, acknowledge the actual overlay button
# using its accessible bounds, and require focus to return to the game.
python3 - <<'PY'
import re, subprocess, time, xml.etree.ElementTree as ET
def adb(*args):
 return subprocess.check_output(['adb',*args],text=True,stderr=subprocess.STDOUT)
for attempt in range(12):
 focus=next((l.strip() for l in adb('shell','dumpsys','window').splitlines() if 'mCurrentFocus=' in l),'')
 print('WINDOW_FOCUS',focus,flush=True)
 if __import__("os").environ.get("AXMOL_PACKAGE","com.ahmednasr.cuetour.nextgen") in focus: break
 if 'ImmersiveModeConfirmation' in focus:
  adb('shell','uiautomator','dump','/sdcard/axmol-system.xml')
  xml=ET.fromstring(adb('shell','cat','/sdcard/axmol-system.xml'))
  matches=[n for n in xml.iter('node') if n.get('text','').strip().lower()=='got it' or n.get('resource-id','').endswith(':id/ok')]
  if not matches: raise RuntimeError('Immersive confirmation visible, but no accessible acknowledgement button')
  bounds=list(map(int,re.findall(r'\d+',matches[0].get('bounds',''))))
  if len(bounds)!=4:raise RuntimeError('Invalid confirmation button bounds')
  adb('shell','input','tap',str((bounds[0]+bounds[2])//2),str((bounds[1]+bounds[3])//2))
 time.sleep(1)
else:raise RuntimeError('Game did not receive window focus')
PY
sleep 2
read -r ox oy w h < <(adb logcat -d -s AXCUE:I | sed -n 's/.*AXMOL_SURFACE \([0-9-]* [0-9-]* [0-9]* [0-9]*\).*/\1/p' | tail -1)
test "$w" -gt "$h"
echo "Surface bounds: $ox $oy $w $h"
# Native scene uses FIXED_HEIGHT, so normalized positions map to the actual GLSurfaceView.
tap(){ adb shell input tap $((ox+w*$1/1000)) $((oy+h*$2/1000)); }
swipe(){ adb shell input swipe $((ox+w*$1/1000)) $((oy+h*$2/1000)) $((ox+w*$3/1000)) $((oy+h*$4/1000)) 650; }
wait_event CLASSIC_NATIVE_HOME_RENDERED
adb exec-out screencap -p > /tmp/axmol-home.png
tap 770 854
wait_event CLASSIC_NATIVE_CUE_LIST_RENDERED
adb exec-out screencap -p > /tmp/axmol-cue-list.png
tap 886 407
wait_event 'AXMOL_BUTTON SAVE'
tap 886 552
wait_event 'AXMOL_BUTTON USE'
tap 770 160
wait_event 'AXMOL_BUTTON NEXT >'
tap 65 64
sleep 1
tap 876 854
wait_event 'AXMOL_BUTTON SETTINGS'
tap $((120*1000*h/(720*w))) 879
wait_event 'AXMOL_BUTTON 3D ARENA'
wait_event AXMOL_3D_MESH_READY
sleep 2
adb exec-out screencap -p > /tmp/axmol-3d-arena.png
# Use position inside the fixed-width controls even on wide screens.
adb logcat -c
tap 55 940
wait_event 'AXMOL_BUTTON BACK'
wait_event CLASSIC_NATIVE_HOME_RENDERED
sleep 1
tap 164 525
wait_event 'CLASSIC_NATIVE_VENUES_RENDERED 0'
tap 859 867
wait_event 'CLASSIC_NATIVE_VENUES_RENDERED 1'
adb exec-out screencap -p > /tmp/axmol-clubs.png
tap 136 867
sleep 1
tap 500 861
wait_event AXMOL_MATCH_RENDERED
wait_event CLASSIC_NATIVE_TABLE_COMPOSED
wait_event CLASSIC_ROOM_BACKGROUND_RENDERED
wait_event 'CLASSIC_NATIVE_RAILS_RENDERED 8/8'
adb exec-out screencap -p > /tmp/axmol-match.png
swipe 965 290 965 550
wait_event NATIVE_SHOT
wait_event NATIVE_SHOT_SETTLED 90
wait_event AXMOL_REPLAY_SAVED
# Replay remains available even if the AI has already started the next shot.
# Controls are fixed design units; calculate from the 720-unit design height.
rx=$((175*1000*h/(720*w)))
tap "$rx" 942
wait_event 'AXMOL_BUTTON REPLAY'
wait_event AXMOL_REPLAY_READY
adb exec-out screencap -p > /tmp/axmol-replay.png
adb logcat -c
tap 810 937
wait_event 'AXMOL_BUTTON 3D VIEW'
wait_event AXMOL_3D_MESH_READY
sleep 2
adb exec-out screencap -p > /tmp/axmol-3d-replay.png
adb shell pidof "$PKG"
if adb logcat -b crash -d | grep -F "$PKG"; then exit 1; fi
echo AXMOL_NATIVE_PLAY_SMOKE_PASSED
