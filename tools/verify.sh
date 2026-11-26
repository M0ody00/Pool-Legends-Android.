#!/usr/bin/env bash
set -euo pipefail
APK=build/Classic-Cue-Tour-Elite-4.2.0.apk
PKG=com.ahmednasr.cuetour.elite
if [[ "${LANE:-beta}" == fast-dev ]] && [[ -f build/Classic-Cue-Tour-Elite-4.3.0-dev.apk ]]; then
 APK=build/Classic-Cue-Tour-Elite-4.3.0-dev.apk
 PKG=com.ahmednasr.cuetour.elite.dev
fi
adb wait-for-device
adb logcat -c
cleanup(){ if [[ -n "${WORLD_PID:-}" ]]; then kill "$WORLD_PID" 2>/dev/null || true; adb reverse --remove tcp:18081 >/dev/null 2>&1 || true; fi; adb logcat -d -s WORLD:I VCT:I CLASSIC:I ULTIMATE:I CHAMPION:I POLISH:I ELITE:I AndroidRuntime:E > /tmp/vct-app-events.log 2>&1 || true; adb logcat -d -b crash > /tmp/vct-crash-buffer.log 2>&1 || true; adb logcat -d -t 3000 > /tmp/vct-device.log 2>&1 || true; adb shell dumpsys window > /tmp/vct-window.log 2>&1 || true; adb exec-out screencap -p > /tmp/vct-final.png || true; }
trap cleanup EXIT
# Emulator-only setup: dismiss the immersive tutorial, not security controls.
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell wm dismiss-keyguard || true
# AOSP launcher may ANR during emulator startup/rotation, especially API 35.
# These controls are only for disposable CI emulators, never for user devices.
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard || true
adb shell am force-stop com.android.launcher3
adb shell am force-stop com.google.android.apps.nexuslauncher
sleep 2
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
seen(){ local logs; logs=$(adb logcat -d -s VCT:I CLASSIC:I ULTIMATE:I WORLD:I CHAMPION:I POLISH:I ELITE:I); grep -qE "$1" <<< "$logs"; }
latest(){ local logs; logs=$(adb logcat -d -s VCT:I CLASSIC:I ULTIMATE:I WORLD:I CHAMPION:I POLISH:I ELITE:I); printf "%s\n" "$logs" | sed -n "s/.* $1 //p" | tail -n 1; }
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
wait_seen 'SCREEN_RENDERED 0'
# Do not inject touches while an unrelated system launcher dialog has focus.
require_game_focus(){
 local focus
 for attempt in $(seq 1 4); do
   assert_alive || return 1
   focus=$(adb shell dumpsys window | grep -m 1 'mCurrentFocus=' || true)
   echo "Window focus: $focus"
   if [[ "$focus" == *"$PKG/"* ]]; then return 0; fi
   case "$focus" in
     *"Application Not Responding: com.android.launcher3"*)
       echo "Recovering AOSP launcher ANR on test emulator"
       adb exec-out screencap -p > /tmp/vct-launcher-anr.png
       adb shell am force-stop com.android.launcher3
       ;;
     *"Application Not Responding: com.google.android.apps.nexuslauncher"*)
       echo "Recovering Google launcher ANR on test emulator"
       adb exec-out screencap -p > /tmp/vct-launcher-anr.png
       adb shell am force-stop com.google.android.apps.nexuslauncher
       ;;
     *"Application Not Responding:"*|*"Application Error:"*)
       echo "Unexpected error window: $focus"; return 1;;
   esac
   adb shell am start -W -n "$PKG/com.ahmednasr.velvetcuetour.MainActivity"
   sleep 2
 done
 echo "Game did not receive input focus: $focus"
 adb shell dumpsys window > /tmp/vct-focus-failure.log
 return 1
}
require_game_focus
sleep 2
assert_alive
adb exec-out screencap -p > /tmp/vct-home.png
tap(){
 require_game_focus
 local vp xy
 vp=$(adb logcat -d -s VCT:I | sed -n 's/.*VCT_VIEWPORT //p' | tail -n 1)
 test -n "$vp"
 local screen; screen=$(latest VCT_SCREEN)
 xy=$(python3 - "$1" "$2" "$vp" "$screen" <<'PY'
import sys
x,y,w,h=map(int,sys.argv[3].split())
s=min(w/1280,h/720)
assert s>0
print(round(x+(w-1280*s)/2+float(sys.argv[1])*s) if sys.argv[4]=="3" else round(x+float(sys.argv[1])*w/1280),round(y+(h-720*s)/2+float(sys.argv[2])*s))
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
   assert_alive || return 1
   if current "$event" "$to"; then return 0; fi
   if ! current "$event" "$from"; then echo "Unexpected $event: $(latest "$event")"; return 1; fi
   tap "$x" "$y"
   for j in $(seq 1 5); do sleep 1; if current "$event" "$to"; then return 0; fi; done
 done
 wait_current "$event" "$to"
}
wait_seen "MUSIC_STARTED"
for id in 1 2 3 4 5; do wait_seen "SOUND_LOADED $id$"; done
change_state 850 610 VCT_SCREEN 0 2
tap 1130 230
wait_seen "CUE_SELECTED 0"
tap 1130 290
wait_seen "FAVORITE 0 true"
tap 1130 397
wait_seen "CUE_SELECTED 1"
tap 420 410
wait_seen "CUE_INSPECT 1"
wait_current VCT_SCREEN 18
adb exec-out screencap -p > /tmp/vct-cue-inspect.png
tap 160 625
tap 405 625
adb shell input keyevent KEYCODE_BACK
change_state 80 45 VCT_SCREEN 18 2
adb exec-out screencap -p > /tmp/vct-cue-list.png
change_state 80 45 VCT_SCREEN 2 0
change_state 210 468 VCT_SCREEN 0 1
tap 1100 620
wait_current VENUE_PREVIEW 1
adb exec-out screencap -p > /tmp/vct-clubs.png
transition 640 615 VCT_MATCH_STARTED
wait_seen "SCREEN_RENDERED 3"
assert_alive
game_point(){
 local vp
 vp=$(adb logcat -d -s VCT:I | sed -n 's/.*VCT_VIEWPORT //p' | tail -n 1)
 python3 - "$1" "$2" "$vp" <<'PY'
import sys
x,y,w,h=map(int,sys.argv[3].split());s=min(w/1280,h/720);a=float(sys.argv[1]);b=float(sys.argv[2])
print(round(x+(w+a*s if a<0 else a*s)),round(y+(h-720*s)/2+b*s))
PY
}
game_tap(){ require_game_focus; local xy; xy=$(game_point "$1" "$2"); adb shell input tap $xy; }
game_tap 55 40
tap 720 485
wait_seen "MATCH_OPTIONS_OPEN"
wait_current VCT_SCREEN 4
tap 80 45
wait_current VCT_SCREEN 3
game_tap 55 40
tap 640 270
# Drag white from opening spot (350,376) beyond the head string; engine clamps to left.
vp=$(latest VCT_VIEWPORT); layout=$(latest GAME_LAYOUT)
read -r ax ay bx by < <(python3 - "$vp" "$layout" <<'PY'
import sys
x,y,w,h=map(int,sys.argv[1].split())
lw,_,bs=map(float,sys.argv[2].split())
s=min(w/1280,h/720)
ox=(lw-1280*bs)/2; oy=110-115*bs
def pt(a,b):return round(x+(ox+a*bs)*s),round(y+(h-720*s)/2+(oy+b*bs)*s)
print(*pt(350,376),*pt(720,300))
PY
)
adb shell input swipe "$ax" "$ay" "$bx" "$by" 400
wait_seen "PLACEMENT x=350 opening=true"
game_tap 640 320
wait_seen "DIRECT_AIM"
game_tap 58 670
wait_seen "AIM_LOCK true"
game_tap 58 670
wait_seen "AIM_LOCK false"
game_tap -58 43
wait_seen "SPIN_OPEN"
tap 724 300
wait_seen "SPIN_SET [1-9][0-9] -[1-9][0-9]"
wait_seen "SPIN_DONE"
game_tap -58 105
wait_seen "CUES_OPEN true"
wait_current VCT_SCREEN 2
adb exec-out screencap -p > /tmp/vct-cues-in-match.png
tap 1130 563
wait_seen "CUE_SELECTED 2"
wait_current VCT_SCREEN 3
require_game_focus
a=$(game_point 58 200); b=$(game_point 58 470)
adb shell input swipe $a $b 650
wait_seen "PULL_RELEASE"
wait_seen "SHOT_PARAMS power=[6-9][0-9] spin=[1-9][0-9],-[1-9][0-9]"
wait_seen "SOUND_PLAY id=3 stream=[1-9][0-9]*"
game_tap -58 105
wait_current VCT_SCREEN 2
adb exec-out screencap -p > /tmp/vct-cues-during-motion.png
change_state 80 45 VCT_SCREEN 2 3
sleep 5
assert_alive
adb exec-out screencap -p > /tmp/vct-shot.png
adb logcat -d -s VCT:I CLASSIC:I ULTIMATE:I > /tmp/vct-interaction.log
python3 tools/check_interaction.py /tmp/vct-interaction.log
game_tap 55 40
tap 640 413
wait_current VCT_SCREEN 0
tap 530 468
wait_seen "MATCH_RESTORED"
wait_current VCT_SCREEN 3
assert_alive
game_tap 55 40
tap 640 413
wait_current VCT_SCREEN 0
change_state 1110 610 VCT_SCREEN 0 4
tap 470 600
wait_seen "SETTING 4"
tap 470 608
tap 630 120
tap 860 205
adb logcat -d -s WORLD:I | grep "SLIDER 0 "
tap 1130 205
change_state 80 45 VCT_SCREEN 4 0
change_state 1110 60 VCT_SCREEN 0 6
adb exec-out screencap -p > /tmp/vct-profile.png
change_state 80 45 VCT_SCREEN 6 0
change_state 210 558 VCT_SCREEN 0 7
adb exec-out screencap -p > /tmp/vct-career.png
change_state 80 45 VCT_SCREEN 7 0
change_state 530 558 VCT_SCREEN 0 8
adb exec-out screencap -p > /tmp/vct-tricks.png
change_state 80 45 VCT_SCREEN 8 0
change_state 530 295 VCT_SCREEN 0 9
adb exec-out screencap -p > /tmp/vct-world-hub.png
change_state 220 235 VCT_SCREEN 9 10
adb exec-out screencap -p > /tmp/vct-world-tour.png
change_state 80 45 VCT_SCREEN 10 9
change_state 865 45 VCT_SCREEN 9 15
adb exec-out screencap -p > /tmp/vct-champion-modes.png
change_state 1115 45 VCT_SCREEN 15 17
adb exec-out screencap -p > /tmp/vct-studio.png
change_state 80 45 VCT_SCREEN 17 15
tap 230 425
wait_seen "VARIANT 4"
wait_current VCT_SCREEN 3
assert_alive
adb exec-out screencap -p > /tmp/vct-coach.png
game_tap 55 40
tap 640 413
wait_current VCT_SCREEN 0
# Navigate the accessibility menu and verify back navigation.
change_state 1110 610 VCT_SCREEN 0 4
tap 150 685
wait_current VCT_SCREEN 16
tap 1000 180
tap 1000 180
change_state 80 45 VCT_SCREEN 16 4
change_state 80 45 VCT_SCREEN 4 0
# Real network integration: Android client connects over ADB reverse to a disposable server.
# No production endpoint, user account, or external network is involved.
mkdir -p work/ui-server
javac -d work/ui-server app/src/main/java/com/ahmednasr/velvetcuetour/{Engine,MatchState}.java server/{WorldServer,WorldAccounts}.java
WORLD_DATA="$(mktemp -d)" PORT=18081 java -cp work/ui-server com.ahmednasr.velvetcuetour.WorldServer >/tmp/vct-world-ui-server.log 2>&1 &
WORLD_PID=$!
adb reverse tcp:18081 tcp:18081
for i in $(seq 1 40); do if grep -q WORLD_SERVER_READY /tmp/vct-world-ui-server.log; then break; fi; sleep .25; done
grep -q WORLD_SERVER_READY /tmp/vct-world-ui-server.log
# Suppress only the disposable emulator's soft keyboard while testing a hardware
# keyboard entry. The application independently disallows fullscreen extract mode.
adb shell settings put secure show_ime_with_hard_keyboard 0
dump_native(){
 adb shell rm -f /sdcard/vct-ui.xml >/dev/null 2>&1 || true
 adb shell uiautomator dump /sdcard/vct-ui.xml >/dev/null 2>&1 || return 1
 adb exec-out cat /sdcard/vct-ui.xml > /tmp/vct-ui.xml || return 1
}
native_point(){
 python3 - "$1" "$2" <<'PY'
import sys,xml.etree.ElementTree as ET,re
try:
 for n in ET.parse('/tmp/vct-ui.xml').iter('node'):
  if n.attrib.get(sys.argv[1],'').upper()==sys.argv[2].upper() and n.attrib.get('enabled')=='true':
   x,y,X,Y=map(int,re.findall(r'\d+',n.attrib['bounds']))
   if X>x and Y>y: print((x+X)//2,(y+Y)//2);break
except Exception: pass
PY
}
native_tap(){
 local kind="$1" wanted="$2" point
 for k in $(seq 1 6); do
  if dump_native; then
   point=$(native_point "$kind" "$wanted")
   if [[ -n "$point" ]]; then adb shell input tap $point; return 0; fi
  fi
  sleep 1
 done
 echo "Native control not found: $wanted"; return 1
}
change_state 530 295 VCT_SCREEN 0 9
change_state 1115 45 VCT_SCREEN 9 13
tap 600 205
native_tap class android.widget.EditText
adb shell input text 'http://127.0.0.1:18081'
sleep 1
# Assert the real editor contains the exact intended URL, not a keyboard suggestion.
dump_native
cp /tmp/vct-ui.xml /tmp/vct-url-entry.log
python3 - <<'PY'
import xml.etree.ElementTree as ET
nodes=list(ET.parse('/tmp/vct-ui.xml').iter('node'))
assert any(n.attrib.get('class')=='android.widget.EditText' and n.attrib.get('text')=='http://127.0.0.1:18081' for n in nodes), 'URL editor did not contain exact intended address'
PY
# Use the real editor's DONE action; if hardware Enter doesn't invoke it, click the
# dialog's actual SAVE button only after the IME is dismissed.
adb shell input keyevent KEYCODE_ENTER
sleep 2
if ! seen "ONLINE_CONFIGURED"; then
 if adb shell dumpsys input_method | grep -E 'mInputShown=true|mIsInputViewShown=true' >/dev/null; then adb shell input keyevent KEYCODE_BACK; sleep 1; fi
 native_tap text SAVE
fi
wait_seen "ONLINE_CONFIGURED"
tap 230 320
wait_seen "ONLINE_ROOM [0-9A-F]{8} SEAT 0"
ROOM=$(adb logcat -d -s WORLD:I | sed -n 's/.*ONLINE_ROOM \([0-9A-F]*\) SEAT 0.*/\1/p' | tail -n 1)
test -n "$ROOM"
python3 - "$ROOM" <<'PY'
import urllib.request,urllib.parse,sys
req=urllib.request.Request("http://127.0.0.1:18081/v1/match",data=urllib.parse.urlencode({"op":"join","room":sys.argv[1]}).encode(),headers={"Content-Type":"application/x-www-form-urlencoded"})
with urllib.request.urlopen(req,timeout=10) as r: out=r.read().decode()
assert 'ok=1' in out and 'seat=1' in out and 'ready=1' in out
# Never print room credentials.
print("SECOND_PLAYER_JOINED")
PY
wait_seen "ONLINE_CONNECTED 0"
wait_current VCT_SCREEN 3
adb exec-out screencap -p > /tmp/vct-online-match.png
for i in $(seq 1 3); do
 if seen "ONLINE_SHOT_REV"; then break; fi
 require_game_focus
 a=$(game_point 58 200); b=$(game_point 58 470)
 adb shell input swipe $a $b 680
 sleep 3
done
wait_seen "ONLINE_SHOT_REV"
assert_alive
echo WORLD_ANDROID_NETWORK_PASSED
game_tap 55 40
tap 640 413
wait_current VCT_SCREEN 0
kill "$WORLD_PID" 2>/dev/null || true
WORLD_PID=""
adb reverse --remove tcp:18081 >/dev/null 2>&1 || true
adb logcat -b crash -d > /tmp/vct-crash.log
if grep -F "$PKG" /tmp/vct-crash.log; then exit 1; fi
adb push "$APK" /data/local/tmp/velvet.apk
adb shell pm install -r /data/local/tmp/velvet.apk | tee /tmp/vct-pm-install.log
grep -q "^Success" /tmp/vct-pm-install.log
adb shell rm /data/local/tmp/velvet.apk
adb uninstall "$PKG" | tee /tmp/vct-uninstall.log
grep -q "^Success" /tmp/vct-uninstall.log
adb install --no-streaming "$APK" | tee /tmp/vct-clean-reinstall.log
grep -q "^Success" /tmp/vct-clean-reinstall.log
echo CLEAN_INSTALL_REINSTALL_PASSED
echo INSTALL_LAUNCH_MATCH_SHOT_AND_UPDATE_PASSED
