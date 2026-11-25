#!/usr/bin/env bash
set -euo pipefail
mkdir -p build
BT="$ANDROID_HOME/build-tools/35.0.1"
KS="$HOME/.android/debug.keystore"
STORE=android
ALIAS=androiddebugkey
KEY=android
owner_signed=false
if [[ -n "${OWNER_KEYSTORE_BASE64:-}${OWNER_STORE_PASSWORD:-}${OWNER_KEY_ALIAS:-}${OWNER_KEY_PASSWORD:-}" ]]; then
  test -n "${OWNER_KEYSTORE_BASE64:-}"
  owner_signed=true
  test -n "${OWNER_STORE_PASSWORD:-}"
  test -n "${OWNER_KEY_ALIAS:-}"
  test -n "${OWNER_KEY_PASSWORD:-}"
  KS="$RUNNER_TEMP/pool-owner.jks"
  printf '%s' "$OWNER_KEYSTORE_BASE64" | base64 -d > "$KS"
  chmod 600 "$KS"
  STORE="$OWNER_STORE_PASSWORD"
  ALIAS="$OWNER_KEY_ALIAS"
  KEY="$OWNER_KEY_PASSWORD"
  trap 'rm -f "$KS"' EXIT
else
  echo 'Using an ephemeral key for CI tests only. Release publishing is disabled.'
fi
export SIGN_STORE="$STORE" SIGN_KEY="$KEY"
cp native/export_presets.cfg "$RUNNER_TEMP/pool-preset.cfg"
for variant in Universal ARM64 ARM32; do
  python3 - "$variant" "$RUNNER_TEMP/pool-preset.cfg" <<'PY'
import sys
from pathlib import Path
v=sys.argv[1]
s=Path(sys.argv[2]).read_text()
for arch,enabled in [('arm64-v8a',v in ('Universal','ARM64')),('armeabi-v7a',v in ('Universal','ARM32')),('x86_64',v=='Universal')]:
    s=s.replace('architectures/'+arch+'=true','architectures/'+arch+'='+str(enabled).lower())
Path('native/export_presets.cfg').write_text(s)
PY
  U="$RUNNER_TEMP/pool-$variant-unsigned.apk"
  A="$RUNNER_TEMP/pool-$variant-aligned.apk"
  APK="build/Pool-Legends-$variant-V2.0.4.apk"
  godot --headless --path native --export-release Android "$U" 2>&1 | tee "/tmp/godot-export-$variant.log"
  test -s "$U"
  if grep -E 'SCRIPT ERROR|Parse Error|Failed to export' "/tmp/godot-export-$variant.log"; then exit 1; fi
  python3 native/fix_providers.py "$U"
  "$BT/zipalign" -P 16 -f 4 "$U" "$A"
  "$BT/apksigner" sign --ks "$KS" --ks-key-alias "$ALIAS" --ks-pass env:SIGN_STORE --key-pass env:SIGN_KEY --min-sdk-version 24 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out "$APK" "$A"
  rm "$U" "$A"
  "$BT/zipalign" -c -P 16 4 "$APK"
  "$BT/apksigner" verify --verbose --print-certs --min-sdk-version 24 --max-sdk-version 35 "$APK" | tee "/tmp/pool-signature-$variant.log"
  "$BT/apksigner" verify --min-sdk-version 29 --max-sdk-version 30 "$APK"
  "$BT/aapt" dump badging "$APK" > "/tmp/pool-manifest-$variant.log"
  grep -q "package: name='com.ahmednasr.poollegends.compat204'" "/tmp/pool-manifest-$variant.log"
  grep -q "^sdkVersion:'24'" "/tmp/pool-manifest-$variant.log"
  "$BT/aapt" dump xmltree "$APK" AndroidManifest.xml > "/tmp/pool-manifest-tree-$variant.log"
  python3 native/check_launcher.py "/tmp/pool-manifest-tree-$variant.log"
  unzip -tq "$APK"
  python3 - "$APK" "$variant" <<'PY'
import sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as z:
    arch={p.split('/')[1] for p in z.namelist() if p.startswith('lib/') and p.endswith('/libgodot_android.so')}
    want={'Universal':{'arm64-v8a','armeabi-v7a','x86_64'},'ARM64':{'arm64-v8a'},'ARM32':{'armeabi-v7a'}}[sys.argv[2]]
    assert arch==want, (arch,want)
    machines={'armeabi-v7a':(1,40),'arm64-v8a':(2,183),'x86_64':(2,62)}
    for entry in z.namelist():
        if entry.startswith('lib/') and entry.endswith('.so'):
            with z.open(entry) as lib:
                header=lib.read(20)
            abi=entry.split('/')[1]
            assert header[:4]==b'\x7fELF' and header[5]==1, entry
            assert (header[4],int.from_bytes(header[18:20],'little'))==machines[abi], entry
    assert 'AndroidManifest.xml' in z.namelist()
    assert any(p.startswith('assets/') for p in z.namelist())
    print('APK ABI and asset checks passed',sys.argv[2],arch)
PY
done
cp "$RUNNER_TEMP/pool-preset.cfg" native/export_presets.cfg
(cd build && sha256sum *.apk > SHA256SUMS.txt)
if [[ -n "${GITHUB_OUTPUT:-}" ]]; then
  echo "owner_signed=$owner_signed" >> "$GITHUB_OUTPUT"
fi
