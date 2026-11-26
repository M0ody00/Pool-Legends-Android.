# V5.5 Rapid Development Edition
Baseline V5.4.2 passed API29/30/35 smoke in run 45851101680. Baseline branch axmol-v5 and verified artifact 15133717470 are unchanged. Development branch rapid-v55.
- fast-dev (default push): x86_64 only, separate .dev package, API30 emulator, hot-reload tests.
- phone-dev (manual dispatch): arm64 only for physical OPPO/Huawei; candidate only, not emulator verified.
- beta: both ABIs, delivery package, all three emulator APIs.
- stable: same matrix, requires owner signing settings; refuses ephemeral keys. Owner secrets must be securely supplied; never commit key files. Ephemeral previews may require clean reinstall.
- ccache launcher set in generated CMake; ccache/Gradle/Ninja, content-addressed cue/art caches with hash checks. Fresh hosted runner still needs first build; future cache hits must be measured. Local persistent build script can reuse an already generated tree.
- Settings > DEV TOOLS in dev package only: FPS, stats, AI next match, orbit, music. Local config hot reload in lobby/options/arena/console:
  adb push nextgen/rapid.properties /sdcard/Android/data/com.ahmednasr.cuetour.nextgen.dev/files/rapid.properties
- RuntimeTuning validates title, RGB, orbit, volume, FPS, AI and stats. Invalid config keeps active values. File capped 4KiB, no internet. Stable package ignores it.
- Java physics tested independently; RuntimeTuning host C++ test. Full scene decomposition, arbitrary texture hot swapping, desktop gameplay preview and physical device profiling remain future work. No V6 feature changes.

## Persistent incremental development
Run full nextgen/build.ps1 once with a persistent RUNNER_TEMP (and AXMOL_BUILD_MODE=fast-dev or phone-dev). Then run nextgen/rebuild_local.ps1 for C++ scene/tuning and NativeBridge changes. It compares file hashes, preserves Ninja build tree, refuses reuse if other tracked build inputs changed, and revalidates output. Fresh full build for asset/schema/engine changes. This local path has not yet been exercised on a persistent runner.
