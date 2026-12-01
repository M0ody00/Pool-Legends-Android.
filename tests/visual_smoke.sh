#!/usr/bin/env bash
set -euo pipefail
# Bound every ADB request: an unresponsive emulator must fail with diagnostics, not consume the whole job.
adb() { timeout --kill-after=5s 25s adb "$@"; }
trap 'echo "SMOKE_FAILED line=$LINENO command=$BASH_COMMAND" >&2' ERR
PKG=com.ahmednasr.cuetour.elite
APK=build/POOL-IMPERIAL-6.0.0.apk
if [[ "${IMPERIAL_PARALLEL_INSTALL:-0}" == "1" ]]; then
  PKG=com.ahmednasr.poolimperial.perfection
  APK=build/POOL-IMPERIAL-6.0.0-INDEPENDENT.apk
fi
mkdir -p diagnostics
timeout --kill-after=5s 60s adb wait-for-device
adb shell input keyevent 82
adb shell settings put global stay_on_while_plugged_in 7
adb shell am force-stop "$PKG"
timeout --kill-after=5s 90s adb install -r "$APK"
adb logcat -c
command adb logcat -v threadtime > diagnostics/runtime.log &
LOG_PID=$!
cleanup() {
  status=$?
  trap - EXIT
  kill -KILL "$LOG_PID" 2>/dev/null || true
  wait "$LOG_PID" 2>/dev/null || true
  if (( status != 0 )); then
    adb logcat -b crash -d || true
    cat diagnostics/runtime.log || true
    adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' || true
  fi
  exit "$status"
}
trap cleanup EXIT
adb shell am start -W -n "$PKG/com.ahmednasr.velvetcuetour.MainActivity" | tee diagnostics/launch.log
grep -F 'Status: ok' diagnostics/launch.log

wait_log() {
  echo "WAIT $1"
  local latest deadline=$((SECONDS+95))
  while (( SECONDS < deadline )); do
    if grep -F "Process: $PKG" diagnostics/runtime.log | grep -F AndroidRuntime >/dev/null || grep -F 'COMPAT_LAUNCH_FAILURE' diagnostics/runtime.log >/dev/null; then
      echo "Application failed while waiting for $1" >&2
      return 1
    fi
    if [[ "$1" == 'SCREEN_RENDERED '* ]]; then
      latest=$(grep -F 'SCREEN_RENDERED ' diagnostics/runtime.log | tail -1 || true)
      if [[ "$latest" == *"$1" ]]; then echo "PASS $1"; return 0; fi
    elif grep -F "$1" diagnostics/runtime.log >/dev/null; then echo "PASS $1"; return 0; fi
    sleep 1
  done
  echo "Missing runtime log: $1" >&2
  return 1
}
tap() {
  local viewport coords
  viewport=$(grep 'VCT_VIEWPORT ' diagnostics/runtime.log | tail -1)
  coords=$(python3 - "$viewport" "$1" "$2" "$3" <<'PY'
import sys
x,y,w,h=map(int,sys.argv[1].split('VCT_VIEWPORT ')[-1].split()[:4])
mode=sys.argv[2]
a,b=map(float,sys.argv[3:5])
scale=min(w/1280,h/720)
if mode=='game':
    xx=x+a*scale
elif mode=='right':
    xx=x+w-a*scale
else:
    xx=x+a*w/1280
yy=y+(h-720*scale)/2+b*scale
print(round(xx),round(yy))
PY
)
  echo "TAP $* -> $coords"
  adb shell input tap $coords
}
wait_log 'POOL_SPLASH_START'
sleep 4
adb exec-out screencap -p > build/splash-preview.png
wait_log 'POOL_SPLASH_COMPLETE'
wait_log 'STANDALONE_READY'
wait_log 'COMPAT_FIRST_FRAME renderer=hardware'
wait_log 'CUE_BOUNDS_VERIFIED 293'
wait_log 'SCREEN_RENDERED 0'
# Save actual emulator screenshots in the short-lived APK artifact for visual verification.
sleep 1
adb exec-out screencap -p > build/lobby-preview.png
for club in 1 2 3 4 5 6 0; do
  tap menu 986 633
  wait_log "VENUE_PREVIEW $club"
done
sleep 1
tap menu 207 438
wait_log 'SCREEN_RENDERED 6'
tap menu 80 45
wait_log 'SCREEN_RENDERED 0'
tap menu 207 243
wait_log 'SCREEN_RENDERED 2'
adb exec-out screencap -p > build/cue-shop-preview.png
tap menu 400 248
wait_log 'SCREEN_RENDERED 18'
tap menu 1000 628
wait_log 'CUE_SELECTED '
wait_log 'SCREEN_RENDERED 2'
# Verify original permanent cue filter, inspect and equip first new cue.
tap menu 1000 115
if [[ "${IMPERIAL_TEST_FIXTURE:-0}" == 1 ]]; then
  wait_log 'CUE_COLLECTION 5 count=2'
  tap menu 400 248
  wait_log 'SCREEN_RENDERED 18'
  tap menu 1000 628
  wait_log 'CUE_SELECTED 293'
  wait_log 'SCREEN_RENDERED 2'
else
  wait_log 'CUE_COLLECTION 5 count=0'
fi
adb exec-out screencap -p > build/imported-cues-preview.png
tap menu 820 115
wait_log 'CUE_COLLECTION 4 count=24'
sleep 1
adb exec-out screencap -p > build/imperial-cues-preview.png
tap menu 400 248
wait_log 'SCREEN_RENDERED 18'
tap menu 1000 628
wait_log 'CUE_SELECTED 269'
wait_log 'SCREEN_RENDERED 2'
tap menu 80 45
wait_log 'SCREEN_RENDERED 0'
# Exercise world portal, bilingual rule screen, custom builder and real mod match.
tap menu 1120 43
wait_log 'SCREEN_RENDERED 27'
adb exec-out screencap -p > build/worlds-preview.png
tap menu 1050 360
wait_log 'SCREEN_RENDERED 28'
adb exec-out screencap -p > build/mod-lab-preview.png
tap menu 480 270
wait_log 'MOD_RULES 1'
wait_log 'SCREEN_RENDERED 29'
tap menu 1040 640
wait_log 'MOD_STARTED 1'
wait_log 'SCREEN_RENDERED 3'
sleep 2
adb exec-out screencap -p > build/red-laser-preview.png
tap game 53 41
tap menu 640 413
wait_log 'SCREEN_RENDERED 28'
tap menu 480 270
wait_log 'SCREEN_RENDERED 29'
tap menu 1050 568
wait_log 'MATCH_RESTORED'
wait_log 'SCREEN_RENDERED 3'
tap game 53 41
tap menu 640 413
wait_log 'SCREEN_RENDERED 28'
tap menu 185 270
wait_log 'MOD_RULES 0'
wait_log 'SCREEN_RENDERED 29'
adb exec-out screencap -p > build/mod-rules-preview.png
tap menu 140 640
wait_log 'SCREEN_RENDERED 33'
adb exec-out screencap -p > build/mod-club-preview.png
tap menu 640 688
wait_log 'SCREEN_RENDERED 29'
tap menu 80 45
wait_log 'SCREEN_RENDERED 28'
tap menu 790 125
tap menu 480 270
wait_log 'MOD_RULES 17'
wait_log 'SCREEN_RENDERED 29'
tap menu 670 640
wait_log 'SCREEN_RENDERED 30'
tap menu 450 195
tap menu 640 640
wait_log 'SCREEN_RENDERED 29'
tap menu 1040 640
wait_log 'MOD_STARTED 17'
wait_log 'SCREEN_RENDERED 3'
tap game 53 41
tap menu 640 413
wait_log 'SCREEN_RENDERED 28'
tap menu 80 45
wait_log 'SCREEN_RENDERED 27'
tap menu 80 45
wait_log 'SCREEN_RENDERED 0'
# Verify the expanded local mode screens, theme selection, and actual career entry.
tap menu 1073 243
wait_log 'SCREEN_RENDERED 22'
tap menu 80 45
wait_log 'SCREEN_RENDERED 9'
tap menu 225 185
wait_log 'SCREEN_RENDERED 21'
adb exec-out screencap -p > build/empire-preview.png
tap menu 640 650
wait_log 'IMPERIAL_MODE 12 0'
wait_log 'SCREEN_RENDERED 3'
tap game 53 41
tap menu 640 413
wait_log 'SCREEN_RENDERED 0'
tap menu 1073 243
wait_log 'SCREEN_RENDERED 22'
tap menu 80 45
wait_log 'SCREEN_RENDERED 9'
tap menu 225 380
wait_log 'SCREEN_RENDERED 24'
tap menu 640 675
tap menu 80 45
wait_log 'SCREEN_RENDERED 9'
tap menu 225 555
wait_log 'SCREEN_RENDERED 17'
tap menu 175 220
wait_log 'SCREEN_RENDERED 34'
adb exec-out screencap -p > build/permanent-tables-preview.png
tap menu 800 95
if [[ "${IMPERIAL_TEST_FIXTURE:-0}" == 1 ]]; then
  wait_log 'TABLE_COLLECTION 2 count=1'
  tap menu 200 205
  wait_log 'PERMANENT_TABLE 12'
else
  wait_log 'TABLE_COLLECTION 2 count=0'
fi
adb exec-out screencap -p > build/miniclip-tables-empty-preview.png
tap menu 490 95
wait_log 'TABLE_COLLECTION 1 count=12'
tap menu 640 650
tap menu 630 205
wait_log 'PERMANENT_TABLE 7'
tap menu 80 45
wait_log 'SCREEN_RENDERED 17'
tap menu 1100 45
wait_log 'SCREEN_RENDERED 25'
tap menu 630 205
wait_log 'TABLE_THEME 1'
tap menu 80 45
wait_log 'SCREEN_RENDERED 9'
tap menu 225 555
wait_log 'SCREEN_RENDERED 17'
tap menu 175 220
wait_log 'SCREEN_RENDERED 34'
tap menu 800 95
if [[ "${IMPERIAL_TEST_FIXTURE:-0}" == 1 ]]; then
  wait_log 'TABLE_COLLECTION 2 count=1'
  tap menu 200 205
  wait_log 'PERMANENT_TABLE 12'
else
  wait_log 'TABLE_COLLECTION 2 count=0'
fi
tap menu 490 95
wait_log 'TABLE_COLLECTION 1 count=12'
tap menu 630 205
wait_log 'PERMANENT_TABLE 1'
tap menu 80 45
wait_log 'SCREEN_RENDERED 17'
tap menu 80 45
wait_log 'SCREEN_RENDERED 9'
tap menu 630 555
wait_log 'SCREEN_RENDERED 23'
tap menu 80 45
wait_log 'SCREEN_RENDERED 9'
tap menu 1030 555
wait_log 'SCREEN_RENDERED 26'
tap menu 80 45
wait_log 'SCREEN_RENDERED 9'
tap menu 80 45
wait_log 'SCREEN_RENDERED 0'
tap menu 1172 687
wait_log 'SCREEN_RENDERED 4'
tap menu 1080 308
wait_log 'QUALITY 2'
tap menu 80 45
wait_log 'SCREEN_RENDERED 0'
tap menu 1234 687
wait_log 'SCREEN_RENDERED 19'
tap menu 1050 245
wait_log 'SCREEN_RENDERED 1'
sleep 1
adb exec-out screencap -p > build/club-selection-preview.png
tap menu 640 688
wait_log 'SCREEN_RENDERED 3'
wait_log 'PERMANENT_TABLE_RENDERED 1'
wait_log 'ROUNDED_TABLE_RENDERED '
tap right 46 561
wait_log 'AIM_SENSITIVITY 0'
tap right 46 198
wait_log 'AIM_SENSITIVITY 100'
tap game 600 380
wait_log 'DIRECT_AIM'
# Verify dragging the sensitivity wheel moves the aiming angle, not merely the label.
viewport=$(grep 'VCT_VIEWPORT ' diagnostics/runtime.log | tail -1)
coords=$(python3 - "$viewport" <<'PY'
import sys
x,y,w,h=map(int,sys.argv[1].split('VCT_VIEWPORT ')[-1].split()[:4]);s=min(w/1280,h/720)
a=round(x+w-46*s);b=y+(h-720*s)/2
print(a,round(b+220*s),a,round(b+500*s))
PY
)
adb shell input swipe $coords 550
wait_log 'SLIDER_AIM_MOVED'
sleep 1
adb exec-out screencap -p > build/match-preview.png
# Execute a real practice shot on Ultra and retain frame-time measurements.
tap game 600 380
coords=$(python3 - "$viewport" <<'PY'
import sys
x,y,w,h=map(int,sys.argv[1].split('VCT_VIEWPORT ')[-1].split()[:4]);s=min(w/1280,h/720);b=y+(h-720*s)/2
print(round(x+58*s),round(b+210*s),round(x+58*s),round(b+535*s))
PY
)
adb shell input swipe $coords 650
wait_log 'VCT_SHOT'
sleep 7
wait_log 'FRAME_P95_MS='
adb shell dumpsys gfxinfo "$PKG" > diagnostics/gfxinfo.log
adb logcat -d -s CHAMPION:I | grep -E 'FRAME_SAMPLE|FRAME_P95_MS' | tee diagnostics/performance.log
grep -q 'quality=2' diagnostics/performance.log
adb shell pidof "$PKG"
adb logcat -d -s AndroidRuntime:E > /tmp/visual-android-runtime.log
if grep -F "Process: $PKG" /tmp/visual-android-runtime.log; then
  cat /tmp/visual-android-runtime.log
  exit 1
fi
echo VISUAL_SMOKE_PASSED
