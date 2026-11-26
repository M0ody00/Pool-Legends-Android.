#!/usr/bin/env bash
set -euo pipefail
PKG=com.ahmednasr.cuetour.nextgen
trap 'adb logcat -d > /tmp/axmol-device.log; adb exec-out screencap -p > /tmp/axmol-final.png' EXIT
adb install build/*.apk
adb logcat -c
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1
wait_event(){ for i in $(seq 1 60); do if adb logcat -d -s AXCUE:I | grep -q "$1"; then return; fi; sleep 1; done; echo "Missing $1"; exit 1; }
wait_event AXMOL_SCENE_READY
adb exec-out screencap -p > /tmp/axmol-home.png
# Use actual screenshot dimensions, landscape only.
read w h < <(python3 - <<'PY'
import struct,subprocess
d=subprocess.check_output(['adb','exec-out','screencap','-p'])
print(*struct.unpack('>II',d[16:24]))
PY
)
test "$w" -gt "$h"
adb shell input tap $((w*19/100)) $((h*49/100))
wait_event AXMOL_MATCH_RENDERED
adb exec-out screencap -p > /tmp/axmol-match.png
adb shell input swipe $((w*96/100)) $((h*29/100)) $((w*96/100)) $((h*55/100)) 650
wait_event NATIVE_SHOT
sleep 3
adb shell pidof "$PKG"
if adb logcat -b crash -d | grep -F "$PKG"; then exit 1; fi
echo AXMOL_NATIVE_PLAY_SMOKE_PASSED
