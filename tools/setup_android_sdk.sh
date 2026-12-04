#!/usr/bin/env bash
set -euo pipefail
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
if [[ ! -d "$SDK" || ! -w "$SDK" ]]; then SDK="${RUNNER_TEMP:-$HOME/.local/share}/android-sdk"; fi
mkdir -p "$SDK"
SDKMANAGER="$SDK/cmdline-tools/latest/bin/sdkmanager"
if [[ ! -x "$SDKMANAGER" ]]; then
  existing=$(find "$SDK/cmdline-tools" -path '*/bin/sdkmanager' -type f -print -quit 2>/dev/null || true)
  if [[ -n "$existing" && -x "$existing" ]]; then
    SDKMANAGER="$existing"
  else
    tmp=$(mktemp -d)
    trap 'rm -rf "$tmp"' EXIT
    url=https://dl.google.com/android/repository/commandlinetools-linux-15859902_latest.zip
    curl --fail --location --retry 3 --connect-timeout 20 "$url" -o "$tmp/tools.zip"
    echo "4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583  $tmp/tools.zip" | sha256sum -c -
    unzip -q "$tmp/tools.zip" -d "$tmp"
    mkdir -p "$SDK/cmdline-tools"
    mv "$tmp/cmdline-tools" "$SDK/cmdline-tools/latest"
  fi
fi
export ANDROID_HOME="$SDK" ANDROID_SDK_ROOT="$SDK"
set +o pipefail
yes | "$SDKMANAGER" --sdk_root="$SDK" --licenses >/dev/null
set -o pipefail
"$SDKMANAGER" --sdk_root="$SDK" "platforms;android-35" "build-tools;35.0.1" "platform-tools" "emulator"
test -x "$SDK/build-tools/35.0.1/aapt2"
test -f "$SDK/platforms/android-35/android.jar"
if [[ -n "${GITHUB_ENV:-}" && -n "${GITHUB_PATH:-}" ]]; then
  printf 'ANDROID_HOME=%s\nANDROID_SDK_ROOT=%s\n' "$SDK" "$SDK" >> "$GITHUB_ENV"
  printf '%s\n%s\n%s\n' "$(dirname "$SDKMANAGER")" "$SDK/platform-tools" "$SDK/emulator" >> "$GITHUB_PATH"
else
  printf 'Android SDK installed at: %s\n' "$SDK"
  printf 'For the build, export ANDROID_HOME=%q\n' "$SDK"
fi
