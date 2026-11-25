#!/usr/bin/env bash
set -euo pipefail
APK=build/Velvet-Cue-Tour-1.0.0.apk
PKG=com.ahmednasr.velvetcuetour
adb wait-for-device
adb logcat -c
trap 'adb logcat -d -t 3000 > /tmp/vct-device.log 2>&1 || true' EXIT
adb install --no-streaming "$APK" | tee /tmp/vct-install.log
grep -q '^Success' /tmp/vct-install.log
adb shell pm path "$PKG" | grep -q '^package:'
adb shell am start -W -n "$PKG/.MainActivity" | tee /tmp/vct-launch.log
grep -q 'Status: ok' /tmp/vct-launch.log
sleep 5
adb shell pidof "$PKG" | grep -Eq '[0-9]+'
adb logcat -d -s VCT:I | grep VCT_READY
adb exec-out screencap -p > /tmp/vct-home.png
# Scale logical UI coordinates to the actual landscape display.
tap() {
 local xy
 xy=$(python3 - "$1" "$2" <<'PY'
import struct,sys
with open('/tmp/vct-home.png','rb') as f:
 f.seek(16);w,h=struct.unpack('>II',f.read(8))
s=min(w/1280,h/720)
print(round((w-1280*s)/2+float(sys.argv[1])*s),round((h-720*s)/2+float(sys.argv[2])*s))
PY
)
 adb shell input tap $xy
}
tap 640 290; sleep 1; tap 180 200; sleep 2
adb logcat -d -s VCT:I | grep VCT_MATCH_STARTED
adb exec-out screencap -p > /tmp/vct-match.png
tap 1000 666; sleep 5
adb logcat -d -s VCT:I | grep VCT_SHOT
adb shell pidof "$PKG" | grep -Eq '[0-9]+'
adb exec-out screencap -p > /tmp/vct-shot.png
adb logcat -b crash -d > /tmp/vct-crash.log
if grep -F "$PKG" /tmp/vct-crash.log; then exit 1; fi
# Also validate the Package Manager local-file installation path and same-key upgrade.
adb push "$APK" /data/local/tmp/velvet.apk
adb shell pm install -r /data/local/tmp/velvet.apk | tee /tmp/vct-pm-install.log
grep -q '^Success' /tmp/vct-pm-install.log
adb shell rm /data/local/tmp/velvet.apk
echo INSTALL_LAUNCH_MATCH_SHOT_AND_UPDATE_PASSED
