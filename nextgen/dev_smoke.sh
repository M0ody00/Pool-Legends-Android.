#!/usr/bin/env bash
set -euo pipefail
PKG=com.ahmednasr.cuetour.nextgen.dev
export AXMOL_PACKAGE="$PKG"
bash nextgen/smoke.sh
adb shell am force-stop "$PKG"
adb logcat -c
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1
wait_event(){ for i in $(seq 1 30); do if adb logcat -d -s AXCUE:I | grep -F "$1" >/dev/null; then echo "PASS $1"; return; fi; sleep 1; done; echo "Missing $1"; exit 1; }
wait_event AXMOL_SCENE_READY
# Disposable AOSP CI emulator only: use root ADB to place the fixture in scoped storage.
adb root
adb wait-for-device
dir="/data/media/0/Android/data/$PKG/files"
adb shell mkdir -p "$dir"
adb shell chmod 0775 "$dir"
printf 'title=RAPID DEV TEST\naccent=10B4FF\nfps=30\nstats=1\norbit=0.5\nvolume=0.2\nai=3\n' >/tmp/rapid.properties
adb push /tmp/rapid.properties "$dir/rapid.properties"
wait_event AXMOL_DEV_CONFIG_RELOADED
adb exec-out screencap -p >/tmp/axmol-dev-reloaded.png
printf 'fps=120\n' >/tmp/rapid.properties
adb push /tmp/rapid.properties "$dir/rapid.properties"
wait_event AXMOL_DEV_CONFIG_REJECTED
adb shell rm "$dir/rapid.properties"
adb shell pidof "$PKG"
if adb logcat -b crash -d | grep -F "$PKG"; then exit 1; fi
echo DEV_HOT_RELOAD_SMOKE_PASSED
