# Installing Pool Legends on Android

Choose the Universal APK from Releases for an unknown device ABI. The native game requires Android 7.0 (API 24) or later. Download the APK asset while signed in to GitHub with repository access. Open the APK on the phone.

## Diagnose “App not installed” without deleting game data

Connect one phone with USB debugging enabled to a trusted computer with Android SDK Platform Tools. Accept the USB debugging prompt. Open a terminal in the platform-tools directory and replace the quoted path below with the downloaded Universal APK path. On Windows PowerShell:

```powershell
.\adb.exe shell getprop ro.build.version.sdk
.\adb.exe shell getprop ro.product.cpu.abilist
.\adb.exe install -r --no-streaming "C:\Downloads\Pool-Legends-Universal-V2.0.2.apk"
```

On macOS or Linux use `./adb` in place of `.\adb.exe`. Save the complete Failure line. The -r option allows updates and keeps game data.

| Installer result | Next action |
|---|---|
| UPDATE_INCOMPATIBLE | Compare signing certificates. An in-place update needs the original signer or a supported signing lineage. Keep the installed game until you decide how to handle saved progress. |
| VERSION_DOWNGRADE | Use a build with a version code at least as high as the installed one. |
| NO_MATCHING_ABIS | Compare the phone's ABI list with the APK. The Universal build includes arm64-v8a, armeabi-v7a and x86_64. |
| INSUFFICIENT_STORAGE | Free internal storage and retry. |
| OLDER_SDK | Check Android API level against the minimum of 24. |
| INVALID_APK or a parse error | Compare the downloaded file's SHA-256 with SHA256SUMS.txt for that release and retain the detailed error. |

## Release signing

Configure the existing owner signing key in Actions secrets POOL_KEYSTORE_BASE64, POOL_STORE_PASSWORD, POOL_KEY_ALIAS and POOL_KEY_PASSWORD. Keep using that key for subsequent releases. A build with no signing secrets still runs CI checks using a temporary key, and skips publication to Releases. Partial configuration fails the build. V2.0.2 run 45652936831 used a temporary key. A new owner key cannot update an installation signed with that temporary key in place.
