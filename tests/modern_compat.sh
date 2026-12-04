#!/usr/bin/env bash
set -euo pipefail
adb() { timeout --kill-after=5s 25s adb "$@"; }
trap 'echo "COMPAT_FAILED line=$LINENO command=$BASH_COMMAND" >&2' ERR
PKG=com.ahmednasr.cuetour.elite
APK=build/POOL-IMPERIAL-6.0.0.apk
if [[ "${IMPERIAL_PARALLEL_INSTALL:-0}" == "1" ]]; then PKG=com.ahmednasr.poolimperial.perfection; APK=build/POOL-IMPERIAL-6.0.0-INDEPENDENT.apk; fi
timeout --kill-after=5s 60s adb wait-for-device
api=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
adb shell wm size 1080x2400
adb shell wm density 420
adb shell input keyevent 82
adb shell settings put global stay_on_while_plugged_in 7
timeout --kill-after=5s 90s adb install -r "$APK"
wait_for() {
 local deadline=$((SECONDS+110))
 echo "WAIT $1"
 while (( SECONDS < deadline )); do
  if adb logcat -b crash -d | grep -F "Process: $PKG" >/dev/null; then adb logcat -b crash -d; return 1; fi
  if adb logcat -d -s VISUAL:V CLASSIC:V AndroidRuntime:E | grep -F 'COMPAT_LAUNCH_FAILURE' >/dev/null; then adb logcat -d -s VISUAL:V CLASSIC:V AndroidRuntime:E; return 1; fi
  if adb logcat -d -s VISUAL:V CLASSIC:V VCT:V | grep -F "$1" >/dev/null; then echo "PASS $1"; return 0; fi
  sleep 1
 done
 adb logcat -d -s VISUAL:V CLASSIC:V VCT:V AndroidRuntime:E
 return 1
}
launch() {
 adb shell am force-stop "$PKG"
 adb logcat -c
 adb shell am start -W -n "$PKG/com.ahmednasr.velvetcuetour.MainActivity" "$@" 
 wait_for 'COMPAT_FIRST_FRAME renderer='
 wait_for 'SCREEN_RENDERED 0'
 wait_for 'CUE_BOUNDS_VERIFIED 293'
 if [[ "${IMPERIAL_TEST_FIXTURE:-0}" == 1 ]]; then wait_for 'CUE_CATALOG_READY 295'; fi
 adb shell pidof "$PKG"
}
launch
wait_for 'COMPAT_FIRST_FRAME renderer=hardware'
adb exec-out screencap -p > "build/android-${api}-lobby.png"
adb shell input keyevent 3
sleep 1
adb shell am start -W -n "$PKG/com.ahmednasr.velvetcuetour.MainActivity"
sleep 2
adb shell pidof "$PKG"
# Explicitly exercise alternative rendering on modern Android.
launch --ez imperial_compat true
wait_for 'COMPAT_FIRST_FRAME renderer=software'
adb exec-out screencap -p > "build/android-${api}-compat.png"
adb logcat -d -s VISUAL:V CLASSIC:V VCT:V AndroidRuntime:E > "diagnostics/compat-api-${api}.log"
echo "ANDROID_COMPAT_PASSED api=$api hardware_and_software"
