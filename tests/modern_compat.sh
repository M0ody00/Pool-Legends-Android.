#!/usr/bin/env bash
set -euo pipefail
PKG=com.ahmednasr.cuetour.elite
APK=build/POOL-IMPERIAL-5.5.0.apk
if [[ "${IMPERIAL_PARALLEL_INSTALL:-0}" == "1" ]]; then PKG=com.ahmednasr.poolimperial.equipment; APK=build/POOL-IMPERIAL-5.5.0-INDEPENDENT.apk; fi
adb wait-for-device
api=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
adb shell wm size 1080x2400
adb shell wm density 420
adb shell input keyevent 82
adb shell settings put global stay_on_while_plugged_in 7
adb install -r "$APK"
wait_for() {
 for i in $(seq 1 100); do
  if adb logcat -b crash -d | grep -F "Process: $PKG" >/dev/null; then adb logcat -b crash -d; return 1; fi
  if adb logcat -d -s VISUAL:V CLASSIC:V AndroidRuntime:E | grep -F 'COMPAT_LAUNCH_FAILURE' >/dev/null; then adb logcat -d -s VISUAL:V CLASSIC:V AndroidRuntime:E; return 1; fi
  if adb logcat -d -s VISUAL:V CLASSIC:V VCT:V | grep -F "$1" >/dev/null; then return 0; fi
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
