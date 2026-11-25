#!/usr/bin/env bash
set -euo pipefail
APK="build/Pool-Legends-Universal-V2.0.4.apk"
PKG="com.ahmednasr.poollegends.compat204"
LOG="/tmp/pool-device-api-$(adb shell getprop ro.build.version.sdk | tr -d '\r').log"
adb wait-for-device
adb logcat -c
trap 'adb logcat -d -t 2000 > "$LOG" 2>&1 || true' EXIT
adb shell getprop ro.build.version.release
adb shell getprop ro.product.cpu.abilist
adb install --no-streaming "$APK" | tee /tmp/pool-install.txt
grep -q '^Success' /tmp/pool-install.txt
adb shell pm path "$PKG" | grep -q '^package:'
ACT="$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER "$PKG" | tr -d '\r' | tail -n1)"
case "$ACT" in "$PKG/"*) ;; *) echo "No launcher activity: $ACT"; exit 1;; esac
adb shell am start -W -n "$ACT" | tee /tmp/pool-start.txt
grep -q 'Status: ok' /tmp/pool-start.txt
sleep 15
adb shell pidof "$PKG" | grep -Eq '[0-9]+'
adb shell dumpsys activity activities > /tmp/pool-activities.txt
grep -E 'mResumedActivity|topResumedActivity|ResumedActivity' /tmp/pool-activities.txt | grep -F "$PKG"
adb logcat -b crash -d > /tmp/pool-crash.txt
if grep -F "$PKG" /tmp/pool-crash.txt; then exit 1; fi
adb logcat -d -t 2000 > "$LOG"
if grep -E 'SCRIPT ERROR|Parse Error|Failed to load script' "$LOG" | grep -i godot; then exit 1; fi
adb exec-out screencap -p > "/tmp/pool-launch-api-$(adb shell getprop ro.build.version.sdk | tr -d '\r').png"
echo "INSTALL_AND_LAUNCH_PASSED"
