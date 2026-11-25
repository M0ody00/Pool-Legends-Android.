#!/usr/bin/env bash
set -eu
apk=verified/Pool-Room-1.0.apk
(cd verified && sha256sum -c SHA256SUMS)
adb install --no-streaming "$apk" | grep Success
adb shell wm size 600x1000
adb shell am start -W -n eg.ahmednasr.poolroom/eg.ahmednasr.pool.TableActivity | grep 'Status: ok'
sleep 2
adb shell input tap 680 310
adb shell input swipe 966 450 966 130 350
sleep 9
adb logcat -d -s PoolRoom:I | tee /tmp/poolroom.log
grep -F 'Player shot 1' /tmp/poolroom.log
grep -F 'Shot settled' /tmp/poolroom.log
adb shell pidof eg.ahmednasr.poolroom
adb shell input tap 505 35
adb shell input tap 595 35
adb shell input tap 690 35
adb shell input keyevent KEYCODE_HOME
sleep 1
adb shell am start -W -n eg.ahmednasr.poolroom/eg.ahmednasr.pool.TableActivity | grep 'Status: ok'
adb shell pidof eg.ahmednasr.poolroom
adb logcat -b crash -d > /tmp/poolroom-crashes
if grep -q 'eg.ahmednasr.poolroom' /tmp/poolroom-crashes; then exit 1; fi
