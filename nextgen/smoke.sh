#!/usr/bin/env bash
set -euo pipefail
PKG="${AXMOL_PACKAGE:-com.ahmednasr.cuetour.nextgen}"
trap 'rc=$?; set +e; adb logcat -d > /tmp/axmol-device.log; adb logcat -b crash -d > /tmp/axmol-crash.log; adb exec-out screencap -p > /tmp/axmol-final.png; adb shell dumpsys window > /tmp/axmol-windows.txt; adb logcat -d -s AXCUE:V AndroidRuntime:E | tail -150; tail -100 /tmp/axmol-crash.log; exit "$rc"' EXIT
# Android 15 shows a first-run immersive confirmation that captures all touches.
# Suppress this emulator-only system tutorial; never bypass an in-game check.
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard || true
adb install build/*.apk
adb logcat -c
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1
app_pid=""
check_alive(){
 if [ -n "$app_pid" ]; then
  local current; current="$(adb shell pidof "$PKG" | tr -d '\r')" || true
  if [ "$current" != "$app_pid" ]; then echo "APP_DIED expected=$app_pid actual=$current"; adb logcat -b crash -d; exit 1; fi
 fi
}
wait_event(){ for i in $(seq 1 "${2:-60}"); do check_alive; if adb logcat -d -s AXCUE:I | grep -F "$1" >/dev/null; then echo "PASS $1"; return; fi; sleep 1; done; echo "Missing $1"; exit 1; }
wait_event AXMOL_SCENE_READY
app_pid="$(adb shell pidof "$PKG" | tr -d '\r')"
test -n "$app_pid"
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
tap(){ local px=$((ox+w*$1/1000)) py=$((oy+h*$2/1000)); echo "UI_TAP $px $py normalized=$1,$2"; adb shell input tap "$px" "$py"; }
# Classic controls use a 1280x720 logical menu stretched to the viewport.
# Test the center of the actual declared hit rectangle, never its edge.
classic_tap(){ local x=$1 y=$2 bw=$3 bh=$4; tap $(((2*x+bw)*1000/2560)) $(((2*y+bh)*1000/1440)); }
# Fixed-height Axmol controls use unscaled design units and the actual surface aspect ratio.
fixed_tap(){ local x=$1 y=$2; tap $((x*1000*h/(720*w))) $((1000-y*1000/720)); }
swipe(){ adb shell input swipe $((ox+w*$1/1000)) $((oy+h*$2/1000)) $((ox+w*$3/1000)) $((oy+h*$4/1000)) 650; }
wait_event CLASSIC_NATIVE_HOME_RENDERED
adb exec-out screencap -p > /tmp/axmol-home.png
classic_tap 1000 36 230 52
wait_event CLASSIC_NATIVE_PROFILE_RENDERED
adb exec-out screencap -p > /tmp/axmol-profile.png
classic_tap 75 222 84 50
wait_event 'AXMOL_BUTTON ICON'
classic_tap 75 496 500 72
wait_event CLASSIC_NATIVE_ABOUT_RENDERED
adb exec-out screencap -p > /tmp/axmol-about.png
classic_tap 28 22 110 48
wait_event 'AXMOL_BUTTON BACK'
classic_tap 28 22 110 48
classic_tap 60 526 300 64
wait_event 'CLASSIC_NATIVE_CHALLENGES_RENDERED 1'
adb exec-out screencap -p > /tmp/axmol-career.png
classic_tap 28 22 110 48
classic_tap 380 526 300 64
wait_event 'CLASSIC_NATIVE_CHALLENGES_RENDERED 2'
adb exec-out screencap -p > /tmp/axmol-tricks.png
classic_tap 70 307 228 40
wait_event 'CLASSIC_NATIVE_MODE kind=2 level=0'
wait_event AXMOL_MATCH_RENDERED
fixed_tap 62 678
classic_tap 28 22 110 48
classic_tap 380 268 300 62
wait_event CLASSIC_NATIVE_WORLD_RENDERED
adb exec-out screencap -p > /tmp/axmol-world-hub.png
classic_tap 56 218 352 47
wait_event 'CLASSIC_NATIVE_CHALLENGES_RENDERED 6'
adb exec-out screencap -p > /tmp/axmol-world-tour.png
classic_tap 28 22 110 48
classic_tap 872 405 352 47
wait_event CLASSIC_NATIVE_ACADEMY_RENDERED
adb exec-out screencap -p > /tmp/axmol-academy.png
classic_tap 28 22 110 48
classic_tap 464 592 352 47
wait_event CLASSIC_NATIVE_HISTORY_RENDERED
classic_tap 28 22 110 48
classic_tap 872 592 352 47
wait_event CLASSIC_NATIVE_ACHIEVEMENTS_RENDERED
classic_tap 28 22 110 48
classic_tap 28 22 110 48
adb logcat -c
classic_tap 730 581 250 68
wait_event 'AXMOL_BUTTON CUES'
wait_event CLASSIC_NATIVE_CUE_LIST_RENDERED
adb exec-out screencap -p > /tmp/axmol-cue-list.png
classic_tap 1040 271 190 44
wait_event 'AXMOL_BUTTON SAVE'
classic_tap 1040 369 190 57
wait_event 'AXMOL_BUTTON USE'
classic_tap 1098 21 155 50
wait_event 'AXMOL_BUTTON SORT'
classic_tap 955 91 298 48
wait_event 'AXMOL_BUTTON CLASSIC'
classic_tap 28 91 298 48
classic_tap 48 217 744 80
wait_event CLASSIC_NATIVE_CUE_INSPECT_RENDERED
adb exec-out screencap -p > /tmp/axmol-cue-inspect.png
classic_tap 55 595 220 65
wait_event 'AXMOL_BUTTON DETAIL'
classic_tap 28 22 110 48
classic_tap 1098 689 150 28
wait_event 'AXMOL_BUTTON NEXT >'
classic_tap 28 22 110 48
wait_event 'AXMOL_BUTTON BACK'
sleep 1
classic_tap 997 581 250 68
wait_event 'AXMOL_BUTTON SETTINGS'
fixed_tap 120 87
wait_event 'AXMOL_BUTTON 3D ARENA'
wait_event AXMOL_3D_MESH_READY
sleep 2
adb exec-out screencap -p > /tmp/axmol-3d-arena.png
# Use position inside the fixed-width controls even on wide screens.
adb logcat -c
fixed_tap 83 44
wait_event 'AXMOL_BUTTON BACK'
wait_event CLASSIC_NATIVE_HOME_RENDERED
sleep 1
classic_tap 60 342 300 72
wait_event 'AXMOL_BUTTON PLAY VS CPU'
wait_event 'CLASSIC_NATIVE_VENUES_RENDERED 0'
classic_tap 995 592 220 64
wait_event 'CLASSIC_NATIVE_VENUES_RENDERED 1'
adb exec-out screencap -p > /tmp/axmol-clubs.png
adb logcat -c
classic_tap 65 592 220 64
wait_event 'CLASSIC_NATIVE_VENUES_RENDERED 0'
classic_tap 450 583 380 75
wait_event 'AXMOL_BUTTON PLAY'
wait_event AXMOL_MATCH_RENDERED
wait_event CLASSIC_NATIVE_TABLE_COMPOSED
wait_event CLASSIC_ROOM_BACKGROUND_RENDERED
wait_event 'CLASSIC_NATIVE_RAILS_RENDERED 8/8'
adb exec-out screencap -p > /tmp/axmol-match.png
# Power gesture uses the fixed right-hand control (48 design units from edge).
power_x=$((1000-48*1000*h/(720*w)))
swipe "$power_x" 290 "$power_x" 550
wait_event NATIVE_SHOT
wait_event NATIVE_SHOT_SETTLED 90
wait_event AXMOL_REPLAY_SAVED
# Replay remains available even if the AI has already started the next shot.
# Controls are fixed design units; calculate from the 720-unit design height.
fixed_tap 175 42
wait_event 'AXMOL_BUTTON REPLAY'
wait_event AXMOL_REPLAY_READY
adb exec-out screencap -p > /tmp/axmol-replay.png
adb logcat -c
tap 810 937
wait_event 'AXMOL_BUTTON 3D VIEW'
wait_event AXMOL_3D_MESH_READY
sleep 2
adb exec-out screencap -p > /tmp/axmol-3d-replay.png
check_alive
if adb logcat -b crash -d | grep -F "$PKG"; then exit 1; fi
echo AXMOL_NATIVE_PLAY_SMOKE_PASSED
