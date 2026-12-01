#!/usr/bin/env bash
set -euo pipefail
if [[ -z "${RUNNER_TEMP:-}" ]]; then
  RUNNER_TEMP="$(mktemp -d)"
  export RUNNER_TEMP
fi
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
BT="$SDK/build-tools/35.0.1"
JAR="$SDK/platforms/android-35/android.jar"
test -f "$JAR"; test -x "$BT/aapt2"; test -x "$BT/d8"
mkdir -p build work/gen work/classes work/dex work/tests
if [[ -f work/reference.apk ]] && ! printf '%s\n' '9deef520defe2acb360fe33f89aabf56a38f22b61c776d103c4a11047307e193  work/reference.apk' | sha256sum -c -; then
  echo 'Cached reference archive is invalid; refusing to use it.' >&2
  exit 1
fi
python3 tools/pack_assets.py
javac -d work/tests app/src/main/java/com/ahmednasr/velvetcuetour/Engine.java app/src/main/java/com/ahmednasr/velvetcuetour/PocketGeometry.java app/src/main/java/com/ahmednasr/velvetcuetour/ModRules.java app/src/main/java/com/ahmednasr/velvetcuetour/Coach.java tests/EngineTests.java tests/ModEngineTests.java app/src/main/java/com/ahmednasr/velvetcuetour/PrecisionAim.java app/src/main/java/com/ahmednasr/velvetcuetour/ImperialModes.java app/src/main/java/com/ahmednasr/velvetcuetour/EquipmentSpec.java app/src/main/java/com/ahmednasr/velvetcuetour/LaserPath.java tests/LaserPathTests.java tests/GameLogicAuditTests.java app/src/main/java/com/ahmednasr/velvetcuetour/CpuPlanner.java app/src/main/java/com/ahmednasr/velvetcuetour/MatchClock.java app/src/main/java/com/ahmednasr/velvetcuetour/MatchReplay.java tests/PerfectionTests.java
java -cp work/tests com.ahmednasr.velvetcuetour.EngineTests | tee /tmp/vct-engine.log
grep -q ENGINE_TESTS_PASSED=1057 /tmp/vct-engine.log
java -cp work/tests com.ahmednasr.velvetcuetour.PrecisionAim | tee /tmp/vct-aim.log
grep -q PRECISION_AIM_TESTS_PASSED=204 /tmp/vct-aim.log
java -cp work/tests com.ahmednasr.velvetcuetour.ImperialModes | tee /tmp/vct-modes.log
grep -q IMPERIAL_MODES_TESTS_PASSED=1691 /tmp/vct-modes.log
java -cp work/tests com.ahmednasr.velvetcuetour.EquipmentSpec | tee /tmp/vct-equipment.log
grep -q EQUIPMENT_SPEC_TESTS_PASSED=132 /tmp/vct-equipment.log
java -cp work/tests com.ahmednasr.velvetcuetour.ModRules | tee /tmp/vct-mods.log
grep -q MOD_RULE_TESTS_PASSED=104 /tmp/vct-mods.log
java -cp work/tests com.ahmednasr.velvetcuetour.ModEngineTests | tee /tmp/vct-modengine.log
grep -q MOD_ENGINE_TESTS_PASSED=33 /tmp/vct-modengine.log
java -cp work/tests com.ahmednasr.velvetcuetour.LaserPathTests | tee /tmp/vct-laser.log
grep -q LASER_PATH_TESTS_PASSED /tmp/vct-laser.log
java -cp work/tests com.ahmednasr.velvetcuetour.GameLogicAuditTests | tee /tmp/vct-audit.log
grep -q GAME_LOGIC_AUDIT_TESTS_PASSED /tmp/vct-audit.log
java -cp work/tests com.ahmednasr.velvetcuetour.PerfectionTests | tee /tmp/vct-perfection.log
grep -q PERFECTION_TESTS_PASSED= /tmp/vct-perfection.log
mkdir -p work/server
javac -d work/server app/src/main/java/com/ahmednasr/velvetcuetour/Engine.java app/src/main/java/com/ahmednasr/velvetcuetour/PocketGeometry.java app/src/main/java/com/ahmednasr/velvetcuetour/ModRules.java app/src/main/java/com/ahmednasr/velvetcuetour/MatchState.java server/WorldServer.java server/WorldAccounts.java tests/WorldAccountTests.java
java -cp work/server com.ahmednasr.velvetcuetour.WorldAccountTests | tee /tmp/vct-account-test.log
WORLD_DATA="$RUNNER_TEMP/world-test-data" PORT=18080 java -cp work/server com.ahmednasr.velvetcuetour.WorldServer > /tmp/vct-server.log 2>&1 &
SERVER_PID=$!
trap 'kill "$SERVER_PID" 2>/dev/null || true' EXIT
python3 tests/test_world_server.py http://127.0.0.1:18080 | tee /tmp/vct-server-test.log
kill "$SERVER_PID"; wait "$SERVER_PID" || true; trap - EXIT
"$BT/aapt2" compile --dir app/src/main/res -o work/res.zip
APP_ID=com.ahmednasr.cuetour.elite
MANIFEST=app/src/main/AndroidManifest.xml
APK_NAME=POOL-IMPERIAL-6.0.0.apk
if [[ "${IMPERIAL_PARALLEL_INSTALL:-0}" == "1" ]]; then
  APP_ID=com.ahmednasr.poolimperial.perfection
  APK_NAME=POOL-IMPERIAL-6.0.0-INDEPENDENT.apk
  MANIFEST=work/parallel-manifest.xml
  sed "s/package=\"com.ahmednasr.cuetour.elite\"/package=\"$APP_ID\"/" app/src/main/AndroidManifest.xml > "$MANIFEST"
fi
"$BT/aapt2" link -I "$JAR" --manifest "$MANIFEST" --java work/gen -o work/unsigned.apk work/res.zip
mapfile -t SRC < <(find app/src/main/java work/gen -name '*.java')
javac -Xlint:all -encoding UTF-8 --release 8 -classpath "$JAR" -d work/classes "${SRC[@]}"
jar cf work/classes.jar -C work/classes .
"$BT/d8" --lib "$JAR" --min-api 23 --output work/dex work/classes.jar
(cd work/dex && zip -q -j ../unsigned.apk classes.dex)
python3 tools/embed_assets.py work/unsigned.apk work/app-assets/classic-assets.zip
if [[ "${IMPERIAL_TEST_FIXTURE:-0}" == "1" ]]; then
  python3 tests/make_equipment_fixture.py work/synthetic-equipment.zip
  python3 tools/imperial_import.py embed work/unsigned.apk work/synthetic-equipment.zip
elif [[ -n "${IMPERIAL_IMPORT_PACK:-}" ]]; then
  # Local or private authorized builder only. Never publish a supplemental pack from a public CI job.
  if [[ "${GITHUB_ACTIONS:-false}" == "true" ]]; then echo "Supplemental import must be built locally" >&2; exit 1; fi
  python3 tools/imperial_import.py embed work/unsigned.apk "$IMPERIAL_IMPORT_PACK"
fi
"$BT/zipalign" -f 4 work/unsigned.apk work/aligned.apk
KS="$RUNNER_TEMP/imperial-signing.jks"; STORE=android; ALIAS=velvettest; KEY=android
SIGNING_MODE=TEST_ONLY
if [[ "${REQUIRE_OWNER_SIGNING:-0}" == "1" && -z "${OWNER_KEYSTORE_BASE64:-}" ]]; then
  echo "Production signing blocked: configure the owner keystore in GitHub Actions secrets." >&2
  exit 1
fi
if [[ -n "${OWNER_KEYSTORE_BASE64:-}" ]]; then
 printf '%s' "$OWNER_KEYSTORE_BASE64" | base64 -d > "$KS"; chmod 600 "$KS"
 STORE="${OWNER_STORE_PASSWORD:?}"; ALIAS="${OWNER_KEY_ALIAS:?}"; KEY="${OWNER_KEY_PASSWORD:?}"
 SIGNING_MODE=OWNER
else
 keytool -genkeypair -keystore "$KS" -storepass "$STORE" -keypass "$KEY" -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=POOL IMPERIAL Test,O=Ahmed Nasr,C=EG"
fi
trap 'rm -f "$KS"' EXIT
export SIGN_STORE="$STORE" SIGN_KEY="$KEY"
APK="build/$APK_NAME"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$ALIAS" --ks-pass env:SIGN_STORE --key-pass env:SIGN_KEY --min-sdk-version 23 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --out "$APK" work/aligned.apk
"$BT/zipalign" -c 4 "$APK"
"$BT/apksigner" verify --verbose --print-certs --min-sdk-version 23 --max-sdk-version 35 "$APK" | tee /tmp/vct-signature.log
CERT_SHA256=$(sed -n "s/^Signer #1 certificate SHA-256 digest: //p" /tmp/vct-signature.log | head -1)
test -n "$CERT_SHA256"
if [[ -n "${OWNER_CERT_SHA256:-}" && "$SIGNING_MODE" == "OWNER" ]]; then
  if [[ "${CERT_SHA256,,}" != "${OWNER_CERT_SHA256,,}" ]]; then
    echo "Owner signing certificate mismatch; refusing to release." >&2; exit 1
  fi
fi
if [[ "$SIGNING_MODE" == "TEST_ONLY" ]]; then
  echo "TEST ONLY: ephemeral certificate; cannot update a differently signed installation." | tee build/INSTALLATION-NOTICE.txt
else
  echo "Owner-signed: update requires the same certificate as the installed app." | tee build/INSTALLATION-NOTICE.txt
fi
printf "SIGNING_MODE=%s\nCERT_SHA256=%s\n" "$SIGNING_MODE" "$CERT_SHA256" | tee build/SIGNING-INFO.txt
"$BT/aapt" dump badging "$APK" | tee /tmp/vct-manifest.log
grep -Fq "package: name='$APP_ID'" /tmp/vct-manifest.log
grep -q "^sdkVersion:'23'" /tmp/vct-manifest.log
grep -q "^targetSdkVersion:'30'" /tmp/vct-manifest.log
grep -q "versionCode='600'" /tmp/vct-manifest.log
grep -Fq "application-label:'POOL IMPERIAL'" /tmp/vct-manifest.log
grep -q "^launchable-activity:" /tmp/vct-manifest.log
if grep -q "android.permission.INTERNET" /tmp/vct-manifest.log; then echo "Offline build unexpectedly requests Internet"; exit 1; fi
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
 assert len([k for k in n if k.startswith("assets/") and not k.startswith("assets/imperial-import/")])==1961
 if "assets/imperial-import/catalog.json" in n:
  im=json.loads(z.read("assets/imperial-import/catalog.json")); assert all(hashlib.sha256(z.read("assets/imperial-import/"+k)).hexdigest()==h for k,h in im["hashes"].items())
 assert all(z.getinfo(k).compress_type==zipfile.ZIP_STORED for k in m["entries"] if k.endswith(".mp3"))
 print("ARCHITECTURE_INDEPENDENT_STANDALONE_APK")
PY

(cd build && sha256sum "$APK_NAME" > SHA256SUMS.txt)
