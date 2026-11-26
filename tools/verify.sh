#!/usr/bin/env bash
set -euo pipefail
APK=build/Classic-Local-Tour-1.0.0.apk
PKG=com.ahmednasr.classiclocal
adb wait-for-device
adb logcat -c
cleanup(){ adb logcat -d -t 3000 > /tmp/vct-device.log 2>&1 || true; adb shell dumpsys window > /tmp/vct-window.log 2>&1 || true; adb exec-out screencap -p > /tmp/vct-final.png || true; }
trap cleanup EXIT
# Emulator-only setup: dismiss the immersive tutorial, not security controls.
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell wm dismiss-keyguard || true
adb install --no-streaming "$APK" | tee /tmp/vct-install.log
grep -q '^Success' /tmp/vct-install.log
adb shell pm path "$PKG" | grep -q '^package:'
adb install --no-streaming build/test-fixture.apk | tee /tmp/vct-fixture-install.log
grep -q "^Success" /tmp/vct-fixture-install.log
adb shell am start -W -n "$PKG/com.ahmednasr.velvetcuetour.MainActivity" | tee /tmp/vct-launch.log
grep -q 'Status: ok' /tmp/vct-launch.log
seen(){ adb logcat -d -s VCT:I | grep -q "$1"; }
wait_seen(){ for i in $(seq 1 25); do if seen "$1"; then return 0; fi; sleep 1; done; echo "Missing expected event: $1"; return 1; }
wait_seen VCT_READY
adb logcat -d -s CLASSIC:I > /tmp/vct-import.log
grep -q "CUE_DECODE_OK count=269" /tmp/vct-import.log
for room in moesPub rackAndRollBar slickWilliesPoolHall chateauBilliard manhattanSkyloft nineBallPalace royalSnookerClub; do grep -q "ROOM_DECODE_OK $room" /tmp/vct-import.log; done
adb logcat -d -s CLASSIC:I | grep 'CLASSIC_IMPORT_OK cues=269 rooms=7'
wait_seen 'VCT_SCREEN 0'
sleep 3
adb shell pidof "$PKG" | grep -Eq '[0-9]+'
adb exec-out screencap -p > /tmp/vct-home.png
tap(){
 local vp xy
 vp=$(adb logcat -d -s VCT:I | sed -n 's/.*VCT_VIEWPORT //p' | tail -n 1)
 test -n "$vp"
 xy=$(python3 - "$1" "$2" "$vp" <<'PY'
import sys
x,y,w,h=map(int,sys.argv[3].split())
s=min(w/1280,h/720)
assert s>0
print(round(x+(w-1280*s)/2+float(sys.argv[1])*s),round(y+(h-720*s)/2+float(sys.argv[2])*s))
PY
)
 echo "Touch logical $1 $2 -> physical $xy"
 adb shell input tap $xy
}
transition(){ local x="$1" y="$2" event="$3"; for i in 1 2 3; do if seen "$event"; then return 0; fi; tap "$x" "$y"; sleep 3; done; wait_seen "$event"; }
transition 275 570 'VCT_SCREEN 2'
tap 180 660; sleep 1; tap 180 385; sleep 1
adb logcat -d -s CLASSIC:I | grep 'CUE_SELECTED 268'
adb exec-out screencap -p > /tmp/vct-last-cue.png
tap 80 45; sleep 1
transition 640 290 'VCT_SCREEN 1'
adb exec-out screencap -p > /tmp/vct-clubs.png
transition 180 200 VCT_MATCH_STARTED
wait_seen 'VCT_SCREEN 3'
adb exec-out screencap -p > /tmp/vct-match.png
transition 1000 666 VCT_SHOT
sleep 5
adb shell pidof "$PKG" | grep -Eq '[0-9]+'
adb exec-out screencap -p > /tmp/vct-shot.png
adb logcat -b crash -d > /tmp/vct-crash.log
if grep -F "$PKG" /tmp/vct-crash.log; then exit 1; fi
adb push "$APK" /data/local/tmp/velvet.apk
adb shell pm install -r /data/local/tmp/velvet.apk | tee /tmp/vct-pm-install.log
grep -q '^Success' /tmp/vct-pm-install.log
adb shell rm /data/local/tmp/velvet.apk
echo INSTALL_LAUNCH_MATCH_SHOT_AND_UPDATE_PASSED
