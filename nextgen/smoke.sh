#!/usr/bin/env bash
set -euo pipefail
PKG=com.ahmednasr.cuetour.nextgen
trap 'adb logcat -d > /tmp/axmol-device.log; adb exec-out screencap -p > /tmp/axmol-final.png; adb shell dumpsys window > /tmp/axmol-windows.txt; adb logcat -d -s AXCUE:V AndroidRuntime:E | tail -150' EXIT
adb install build/*.apk
adb logcat -c
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1
wait_event(){ for i in $(seq 1 "${2:-60}"); do if adb logcat -d -s AXCUE:I | grep -q "$1"; then echo "PASS $1"; return; fi; sleep 1; done; echo "Missing $1"; exit 1; }
wait_event AXMOL_SCENE_READY
wait_event AXMOL_SURFACE
sleep 3
read -r ox oy w h < <(adb logcat -d -s AXCUE:I | sed -n 's/.*AXMOL_SURFACE \([0-9-]* [0-9-]* [0-9]* [0-9]*\).*/\1/p' | tail -1)
test "$w" -gt "$h"
echo "Surface bounds: $ox $oy $w $h"
# Native scene uses FIXED_HEIGHT, so normalized positions map to the actual GLSurfaceView.
tap(){ adb shell input tap $((ox+w*$1/1000)) $((oy+h*$2/1000)); }
swipe(){ adb shell input swipe $((ox+w*$1/1000)) $((oy+h*$2/1000)) $((ox+w*$3/1000)) $((oy+h*$4/1000)) 650; }
adb exec-out screencap -p > /tmp/axmol-home.png
tap 500 647
wait_event 'AXMOL_BUTTON 3D ARENA'
wait_event AXMOL_3D_MESH_READY
sleep 2
adb exec-out screencap -p > /tmp/axmol-3d-arena.png
# Use position inside the fixed-width controls even on wide screens.
tap 55 940
wait_event 'AXMOL_BUTTON BACK'
sleep 1
tap 165 490
wait_event AXMOL_MATCH_RENDERED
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
