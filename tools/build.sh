#!/usr/bin/env bash
set -euo pipefail
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
BT="$SDK/build-tools/35.0.1"
JAR="$SDK/platforms/android-35/android.jar"
test -f "$JAR"; test -x "$BT/aapt2"; test -x "$BT/d8"
mkdir -p build work/gen work/classes work/dex work/tests
# Isolated preview application, never replaces the verified Elite 4.2 installation.
PKG=com.ahmednasr.cuetour.elite
VERSION=420
MANIFEST=app/src/main/AndroidManifest.xml
APK_NAME=Classic-Cue-Tour-Elite-4.2.0.apk
if [[ "${LANE:-beta}" == fast-dev ]]; then
 PKG=com.ahmednasr.cuetour.elite.dev
 VERSION=430
 APK_NAME=Classic-Cue-Tour-Elite-4.3.0-dev.apk
 MANIFEST=work/dev-manifest.xml
 sed 's/package="com.ahmednasr.cuetour.elite"/package="com.ahmednasr.cuetour.elite.dev"/;s/versionCode="420"/versionCode="430"/;s/versionName="4.2.0-elite"/versionName="4.3.0-dev"/;s/android:label="Classic Cue Tour Elite"/android:label="Classic Cue Tour Elite DEV"/' app/src/main/AndroidManifest.xml > "$MANIFEST"
fi
# Separate developer and original signing identities; never expose owner key to preview.
if [[ "${LANE:-beta}" == fast-dev ]]; then unset OWNER_KEYSTORE_BASE64 OWNER_STORE_PASSWORD OWNER_KEY_ALIAS OWNER_KEY_PASSWORD; fi
javac -d work/tests app/src/main/java/com/ahmednasr/velvetcuetour/EliteTuning.java tests/EliteTuningTests.java
java -cp work/tests com.ahmednasr.velvetcuetour.EliteTuningTests
python3 tools/pack_assets.py
javac -d work/tests app/src/main/java/com/ahmednasr/velvetcuetour/Engine.java app/src/main/java/com/ahmednasr/velvetcuetour/Coach.java tests/EngineTests.java
java -cp work/tests com.ahmednasr.velvetcuetour.EngineTests | tee /tmp/vct-engine.log
grep -q ENGINE_TESTS_PASSED=1057 /tmp/vct-engine.log
mkdir -p work/server
javac -d work/server app/src/main/java/com/ahmednasr/velvetcuetour/Engine.java app/src/main/java/com/ahmednasr/velvetcuetour/MatchState.java server/WorldServer.java server/WorldAccounts.java tests/WorldAccountTests.java
java -cp work/server com.ahmednasr.velvetcuetour.WorldAccountTests | tee /tmp/vct-account-test.log
WORLD_DATA="$RUNNER_TEMP/world-test-data" PORT=18080 java -cp work/server com.ahmednasr.velvetcuetour.WorldServer > /tmp/vct-server.log 2>&1 &
SERVER_PID=$!
trap 'kill "$SERVER_PID" 2>/dev/null || true' EXIT
python3 tests/test_world_server.py http://127.0.0.1:18080 | tee /tmp/vct-server-test.log
kill "$SERVER_PID"; wait "$SERVER_PID" || true; trap - EXIT
"$BT/aapt2" compile --dir app/src/main/res -o work/res.zip
"$BT/aapt2" link -I "$JAR" --manifest "$MANIFEST" --java work/gen -o work/unsigned.apk work/res.zip
mapfile -t SRC < <(find app/src/main/java work/gen -name '*.java')
javac -source 8 -target 8 -classpath "$JAR" -d work/classes "${SRC[@]}"
jar cf work/classes.jar -C work/classes .
"$BT/d8" --lib "$JAR" --min-api 23 --output work/dex work/classes.jar
(cd work/dex && zip -q -j ../unsigned.apk classes.dex)
python3 tools/embed_assets.py work/unsigned.apk work/app-assets/classic-assets.zip
"$BT/zipalign" -f 4 work/unsigned.apk work/aligned.apk
KS="$RUNNER_TEMP/velvet-test.jks"; STORE=android; ALIAS=velvettest; KEY=android
if [[ -n "${OWNER_KEYSTORE_BASE64:-}" ]]; then
 printf '%s' "$OWNER_KEYSTORE_BASE64" | base64 -d > "$KS"; chmod 600 "$KS"
 STORE="${OWNER_STORE_PASSWORD:?}"; ALIAS="${OWNER_KEY_ALIAS:?}"; KEY="${OWNER_KEY_PASSWORD:?}"
else
 keytool -genkeypair -keystore "$KS" -storepass "$STORE" -keypass "$KEY" -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Velvet Cue Tour Test,O=Ahmed Nasr,C=EG"
fi
trap 'rm -f "$KS"' EXIT
export SIGN_STORE="$STORE" SIGN_KEY="$KEY"
APK="build/$APK_NAME"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$ALIAS" --ks-pass env:SIGN_STORE --key-pass env:SIGN_KEY --min-sdk-version 23 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --out "$APK" work/aligned.apk
"$BT/zipalign" -c 4 "$APK"
"$BT/apksigner" verify --verbose --print-certs --min-sdk-version 23 --max-sdk-version 35 "$APK" | tee /tmp/vct-signature.log
"$BT/aapt" dump badging "$APK" | tee /tmp/vct-manifest.log
grep -q "package: name='$PKG'" /tmp/vct-manifest.log
grep -q "^sdkVersion:'23'" /tmp/vct-manifest.log
grep -q "^targetSdkVersion:'30'" /tmp/vct-manifest.log
grep -q "versionCode='$VERSION'" /tmp/vct-manifest.log
grep -q "^launchable-activity:" /tmp/vct-manifest.log
grep -q "Verified using v1 scheme (JAR signing): true" /tmp/vct-signature.log
grep -q "Verified using v2 scheme (APK Signature Scheme v2): true" /tmp/vct-signature.log
unzip -tq "$APK"
python3 - "$APK" <<'PY'
import zipfile,sys
with zipfile.ZipFile(sys.argv[1]) as z:
 n=z.namelist()
 assert 'classes.dex' in n and 'AndroidManifest.xml' in n
 assert not any(s.startswith('lib/') or s.endswith('.so') for s in n)
 import json,hashlib
 m=json.loads(z.read("assets/asset-manifest.json"))
 assert m["count"]==1960 and m["source_sha256"]=="9deef520defe2acb360fe33f89aabf56a38f22b61c776d103c4a11047307e193"
 assert all(hashlib.sha256(z.read(k)).hexdigest()==h for k,h in m["entries"].items())
 assert len([k for k in n if k.startswith("assets/")])==1961
 assert all(z.getinfo(k).compress_type==zipfile.ZIP_STORED for k in m["entries"] if k.endswith(".mp3"))
 print("ARCHITECTURE_INDEPENDENT_STANDALONE_APK")
PY

(cd build && sha256sum "$APK_NAME" > SHA256SUMS.txt)
