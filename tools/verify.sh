#!/usr/bin/env bash
set -euo pipefail
APK=build/Classic-Cue-Tour-Interactive-1.3.0.apk
PKG=com.ahmednasr.cuetour.interactive
adb wait-for-device
adb logcat -c
cleanup(){ adb logcat -d -t 3000 > /tmp/vct-device.log 2>&1 || true; adb shell dumpsys window > /tmp/vct-window.log 2>&1 || true; adb exec-out screencap -p > /tmp/vct-final.png || true; }
trap cleanup EXIT
# Emulator-only setup: dismiss the immersive tutorial, not security controls.
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell wm dismiss-keyguard || true
# Require a clean package identity. The previous standalone APK must not conflict.
if adb shell pm path "$PKG" | grep -q '^package:'; then echo "Expected clean install"; exit 1; fi
adb push "$APK" /data/local/tmp/cuetour-clean.apk
adb shell pm install /data/local/tmp/cuetour-clean.apk | tee /tmp/vct-install.log
adb shell rm /data/local/tmp/cuetour-clean.apk
grep -q '^Success' /tmp/vct-install.log
adb shell pm path "$PKG" | grep -q '^package:'
if adb shell pm path com.geewa.PLTMobile | grep -q "^package:"; then echo "Original app unexpectedly installed"; exit 1; fi
adb shell am start -W -n "$PKG/com.ahmednasr.velvetcuetour.MainActivity" | tee /tmp/vct-launch.log
grep -q 'Status: ok' /tmp/vct-launch.log
seen(){ local logs; logs=$(adb logcat -d -s VCT:I CLASSIC:I); grep -qE "$1" <<< "$logs"; }
latest(){ local logs; logs=$(adb logcat -d -s VCT:I CLASSIC:I); printf "%s\n" "$logs" | sed -n "s/.* $1 //p" | tail -n 1; }
current(){ [[ "$(latest "$1")" == "$2" ]]; }
wait_current(){ for i in $(seq 1 30); do if current "$1" "$2"; then return 0; fi; sleep 1; done; echo "Expected current $1=$2, actual=$(latest "$1")"; return 1; }
assert_alive(){ local crash; crash=$(adb logcat -b crash -d); if grep -F "$PKG" <<< "$crash"; then echo "Application crashed"; return 1; fi; adb shell pidof "$PKG" | grep -Eq "[0-9]+"; }
wait_seen(){ for i in $(seq 1 40); do if seen "$1"; then return 0; fi; assert_alive || return 1; sleep 1; done; echo "Missing expected event: $1"; return 1; }
wait_seen STANDALONE_READY
adb shell run-as "$PKG" du -sk files cache > /tmp/vct-storage.log 2>&1 || true
if adb shell run-as "$PKG" ls files 2>/dev/null | grep -q classic-bundled; then echo "Unexpected duplicate asset copy"; exit 1; fi
wait_seen VCT_READY
adb logcat -d -s CLASSIC:I > /tmp/vct-import.log
grep -q "CUE_DECODE_OK count=269" /tmp/vct-import.log
grep -q "AUDIO_DECODE_OK music=7 sounds=17" /tmp/vct-import.log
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
# Drive the real UI. Confirm every state before progressing; avoid historical screen matches.
change_state(){
 local x="$1" y="$2" event="$3" from="$4" to="$5"
 for i in $(seq 1 6); do
   if current "$event" "$to"; then return 0; fi
   if ! current "$event" "$from"; then echo "Unexpected $event: $(latest "$event")"; return 1; fi
   tap "$x" "$y"
   for j in $(seq 1 5); do sleep 1; if current "$event" "$to"; then return 0; fi; done
 done
 wait_current "$event" "$to"
}
wait_seen "MUSIC_STARTED"
for id in 1 2 3 4 5; do wait_seen "SOUND_LOADED $id$"; done
change_state 275 570 VCT_SCREEN 0 2
wait_current CUE_PAGE 0
adb exec-out screencap -p > /tmp/vct-cue-first.png
change_state 150 625 CUE_PAGE 0 268
adb exec-out screencap -p > /tmp/vct-cue-last-page.png
transition 1000 510 "^.*CUE_SELECTED 268$"
wait_current CUE_SELECTED 268
adb exec-out screencap -p > /tmp/vct-last-cue.png
change_state 80 45 VCT_SCREEN 2 0
change_state 640 290 VCT_SCREEN 0 1
tap 1100 610
wait_current VENUE_PREVIEW 1
adb exec-out screencap -p > /tmp/vct-clubs.png
transition 640 605 VCT_MATCH_STARTED
wait_seen 'VCT_SCREEN 3'
wait_seen 'SCREEN_RENDERED 3'
assert_alive
adb exec-out screencap -p > /tmp/vct-game-before-controls.png
# Right-edge controls use the actual landscape viewport and uniform scaling.
game_tap(){
 local vp xy
 vp=$(adb logcat -d -s VCT:I | sed -n 's/.*VCT_VIEWPORT //p' | tail -n 1)
 xy=$(python3 - "$1" "$2" "$vp" <<'PY'
import sys
x,y,w,h=map(int,sys.argv[3].split());s=min(w/1280,h/720)
a=float(sys.argv[1]);b=float(sys.argv[2])
print(round(x+w+a*s),round(y+(h-720*s)/2+b*s))
PY
)
 adb shell input tap $xy
}
game_tap -61 460
wait_seen 'POWER_SET 1[0-9]
adb exec-out screencap -p > /tmp/vct-match.png
game_tap -61 618
wait_seen VCT_SHOT
wait_seen 'SHOT_PARAMS power=8[0-9] spin=[1-9][0-9],-[1-9][0-9]'
wait_seen 'SOUND_PLAY id=3 stream=[1-9][0-9]*'
assert_alive
sleep 5
assert_alive
adb exec-out screencap -p > /tmp/vct-shot.png
adb logcat -b crash -d > /tmp/vct-crash.log
if grep -F "$PKG" /tmp/vct-crash.log; then exit 1; fi
adb push "$APK" /data/local/tmp/velvet.apk
adb shell pm install -r /data/local/tmp/velvet.apk | tee /tmp/vct-pm-install.log
grep -q '^Success' /tmp/vct-pm-install.log
adb shell rm /data/local/tmp/velvet.apk
# Remove only the test app on the disposable emulator and verify a second clean install.
adb uninstall "$PKG" | tee /tmp/vct-uninstall.log
grep -q '^Success' /tmp/vct-uninstall.log
adb install --no-streaming "$APK" | tee /tmp/vct-clean-reinstall.log
grep -q '^Success' /tmp/vct-clean-reinstall.log
echo CLEAN_INSTALL_REINSTALL_PASSED
echo INSTALL_LAUNCH_MATCH_SHOT_AND_UPDATE_PASSED

game_tap -61 220
wait_seen 'POWER_SET 8[0-9]
adb exec-out screencap -p > /tmp/vct-match.png
game_tap -61 618
wait_seen VCT_SHOT
wait_seen 'SOUND_PLAY .*stream=[1-9]'
sleep 5
adb shell pidof "$PKG" | grep -Eq '[0-9]+'
adb exec-out screencap -p > /tmp/vct-shot.png
adb logcat -b crash -d > /tmp/vct-crash.log
if grep -F "$PKG" /tmp/vct-crash.log; then exit 1; fi
adb push "$APK" /data/local/tmp/velvet.apk
adb shell pm install -r /data/local/tmp/velvet.apk | tee /tmp/vct-pm-install.log
grep -q '^Success' /tmp/vct-pm-install.log
adb shell rm /data/local/tmp/velvet.apk
# Remove only the test app on the disposable emulator and verify a second clean install.
adb uninstall "$PKG" | tee /tmp/vct-uninstall.log
grep -q '^Success' /tmp/vct-uninstall.log
adb install --no-streaming "$APK" | tee /tmp/vct-clean-reinstall.log
grep -q '^Success' /tmp/vct-clean-reinstall.log
echo CLEAN_INSTALL_REINSTALL_PASSED
echo INSTALL_LAUNCH_MATCH_SHOT_AND_UPDATE_PASSED

game_tap -61 53
wait_seen 'SPIN_OPEN'
tap 686 322
wait_seen 'SPIN_SET [1-9][0-9] -[1-9][0-9]'
tap 640 507
wait_seen 'SPIN_DONE'
assert_alive
adb exec-out screencap -p > /tmp/vct-match.png
game_tap -61 618
wait_seen VCT_SHOT
wait_seen 'SOUND_PLAY .*stream=[1-9]'
sleep 5
adb shell pidof "$PKG" | grep -Eq '[0-9]+'
adb exec-out screencap -p > /tmp/vct-shot.png
adb logcat -b crash -d > /tmp/vct-crash.log
if grep -F "$PKG" /tmp/vct-crash.log; then exit 1; fi
adb push "$APK" /data/local/tmp/velvet.apk
adb shell pm install -r /data/local/tmp/velvet.apk | tee /tmp/vct-pm-install.log
grep -q '^Success' /tmp/vct-pm-install.log
adb shell rm /data/local/tmp/velvet.apk
# Remove only the test app on the disposable emulator and verify a second clean install.
adb uninstall "$PKG" | tee /tmp/vct-uninstall.log
grep -q '^Success' /tmp/vct-uninstall.log
adb install --no-streaming "$APK" | tee /tmp/vct-clean-reinstall.log
grep -q '^Success' /tmp/vct-clean-reinstall.log
echo CLEAN_INSTALL_REINSTALL_PASSED
echo INSTALL_LAUNCH_MATCH_SHOT_AND_UPDATE_PASSED
