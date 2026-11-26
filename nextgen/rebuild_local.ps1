# Reuse a locally persistent build tree after a successful build.ps1 in the same RUNNER_TEMP.
# Hosted runners are ephemeral; this is for local/persistent runner use.
$ErrorActionPreference = 'Stop'
$root=(Get-Location).Path
if (-not $env:AXMOL_BUILD_MODE) {$env:AXMOL_BUILD_MODE='fast-dev'}
$mode=$env:AXMOL_BUILD_MODE
if ($mode -notin @('fast-dev','phone-dev')) {throw 'Incremental local workflow is for development only'}
if (-not $env:RUNNER_TEMP) {throw 'Set RUNNER_TEMP to your persistent work directory'}
$engine=Join-Path $env:RUNNER_TEMP 'axmol-2.11.2'
$project=Join-Path $env:RUNNER_TEMP 'CueNext'
if (-not (Test-Path "$project/.rapid-build-state.json")) {throw 'No compatible prepared project; run full build first'}
python3 nextgen/local_build_state.py $root $project check
if ($LASTEXITCODE -ne 0) {throw 'Fresh project required; do not reuse stale generated assets'}
function Copy-Changed($src,$dst) {
 if (-not (Test-Path $dst) -or (Get-FileHash $src).Hash -ne (Get-FileHash $dst).Hash) {
  Copy-Item $src $dst -Force
  Write-Host "UPDATED $dst"
 }
}
foreach ($file in @('MainScene.cpp','MainScene.h','RuntimeTuning.h')) {Copy-Changed "$root/nextgen/$file" "$project/Source/$file"}
Copy-Changed "$root/nextgen/NativeBridge.java" "$project/proj.android/app/src/com/ahmednasr/velvetcuetour/NativeBridge.java"
$arch=if ($mode -eq 'fast-dev') {'x64'} else {'arm64'}
# Avoid old signed/unsigned outputs causing ambiguous discovery; leave CMake/Ninja object files intact.
Get-ChildItem -Path "$project/proj.android" -Recurse -Filter '*.apk' | Where-Object {$_.FullName -match '[/\\]outputs[/\\]'} | Remove-Item -Force
Push-Location $engine
try {
 ./setup.ps1 -p android
 if ($LASTEXITCODE -ne 0) {throw 'Axmol setup failed'}
 axmol -p android -a $arch -d $project
 if ($LASTEXITCODE -ne 0) {throw 'Incremental build failed'}
 python3 "$root/nextgen/package_apk.py" $project "$root/build/Pool-Legends-5.5.0-$mode.apk"
 if ($LASTEXITCODE -ne 0) {throw 'APK verification failed'}
} finally {Pop-Location}
