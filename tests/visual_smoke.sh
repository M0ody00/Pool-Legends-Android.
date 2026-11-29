#!/usr/bin/env bash
set -euo pipefail
PKG=com.ahmednasr.cuetour.elite
adb install -r build/Classic-Cue-Tour-Ultimate-Visual-5.0.0.apk
adb logcat -c
adb shell am start -W -n "$PKG/com.ahmednasr.velvetcuetour.MainActivity"
wait_log() {
  for _ in $(seq 1 40); do
    if [[ "$1" == 'SCREEN_RENDERED '* ]]; then
      latest=$(adb logcat -d -s CLASSIC:I | grep -F 'SCREEN_RENDERED ' | tail -1 || true)
      if [[ "$latest" == *"$1" ]]; then return 0; fi
    elif adb logcat -d | grep -F "$1" >/dev/null; then return 0; fi
    sleep 1
  done
  adb logcat -d -t 250
  echo "Missing runtime log: $1" >&2
  return 1
}
tap() {
  local viewport coords
  viewport=$(adb logcat -d -s VCT:I | grep 'VCT_VIEWPORT ' | tail -1)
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
  adb shell input tap $coords
}
wait_log 'SCREEN_RENDERED 0'
tap menu 140 325
wait_log 'SCREEN_RENDERED 6'
tap menu 80 45
wait_log 'SCREEN_RENDERED 0'
tap menu 890 54
wait_log 'SCREEN_RENDERED 20'
tap menu 1220 648
wait_log 'GALLERY_SELECTION '
tap menu 1080 574
wait_log 'CUE_FX '
tap menu 1060 449
wait_log 'CUE_SELECTED '
tap menu 80 45
wait_log 'SCREEN_RENDERED 0'
tap menu 890 390
wait_log 'SCREEN_RENDERED 1'
tap menu 640 620
wait_log 'SCREEN_RENDERED 3'
tap right 46 620
wait_log 'AIM_SENSITIVITY 0'
tap right 46 174
wait_log 'AIM_SENSITIVITY 100'
tap game 600 380
wait_log 'DIRECT_AIM'
adb shell pidof "$PKG"
adb logcat -d -s AndroidRuntime:E > /tmp/visual-android-runtime.log
if grep -F "Process: $PKG" /tmp/visual-android-runtime.log; then
  cat /tmp/visual-android-runtime.log
  exit 1
fi
echo VISUAL_SMOKE_PASSED
