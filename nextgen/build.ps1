$ErrorActionPreference = 'Stop'
$root = (Get-Location).Path
if (-not $env:AXMOL_BUILD_MODE) { $env:AXMOL_BUILD_MODE = 'beta' }
$mode = $env:AXMOL_BUILD_MODE
switch ($mode) {
 'fast-dev' { $arch = 'x64'; $id = 'com.ahmednasr.cuetour.nextgen.dev' }
 'phone-dev' { $arch = 'arm64'; $id = 'com.ahmednasr.cuetour.nextgen.dev' }
 'beta' { $arch = 'arm64;x64'; $id = 'com.ahmednasr.cuetour.nextgen' }
 'stable' { $arch = 'arm64;x64'; $id = 'com.ahmednasr.cuetour.nextgen'; if (-not $env:OWNER_KEYSTORE_BASE64) { throw 'Stable release requires owner signing key' } }
 default { throw 'Unknown build mode' }
}
Write-Host "BUILD_MODE=$mode ABI=$arch APPLICATION_ID=$id"
$engine = Join-Path $env:RUNNER_TEMP 'axmol-2.11.2'
git clone --depth 1 --branch v2.11.2 --recursive https://github.com/axmolengine/axmol.git $engine
if ($LASTEXITCODE -ne 0) { throw 'clone failed' }
$sha = (git -C $engine rev-parse HEAD).Trim()
if ($sha -ne '41aae3f0b83876cea626ac7d2bc0d792c8e8f1b5') { throw 'unexpected Axmol revision' }
# Upstream r23d canary artifact was removed (HTTP 404). Use public stable r27d.
$profiles = Join-Path $engine '1k/build.profiles'
(Get-Content $profiles -Raw).Replace('ndk=r23d','ndk=r27d').Replace('min_sdk=17','min_sdk=23') | Set-Content $profiles -NoNewline
python3 tools/pack_assets.py
if ($LASTEXITCODE -ne 0) { throw 'asset validation failed' }
Push-Location $engine
try {
  ./setup.ps1 -p android
  if ($LASTEXITCODE -ne 0) { throw 'Axmol setup failed' }
  axmol new -p $id -d $env:RUNNER_TEMP -l cpp CueNext
  if ($LASTEXITCODE -ne 0) { throw 'project generation failed' }
  $project = Join-Path $env:RUNNER_TEMP 'CueNext'
  python3 "$root/nextgen/prepare.py" $root $project
  if ($LASTEXITCODE -ne 0) { throw 'prepare failed' }
  python3 "$root/nextgen/cache_art.py" "$root" "$project/Content/elite"
  if ($LASTEXITCODE -ne 0) { throw 'art generation failed' }
  python3 "$root/nextgen/verify_mesh.py" "$project/Content/elite/3d"
  if ($LASTEXITCODE -ne 0) { throw 'mesh validation failed' }
  axmol -p android -a $arch -d $project
  if ($LASTEXITCODE -ne 0) { throw 'Axmol Android build failed' }
  # Gradle's release APK is unsigned unless a keystore is configured.
  # Discover the universal release APK by its actual contents, then align/sign/verify it.
  python3 "$root/nextgen/package_apk.py" "$project" "$root/build/Pool-Legends-5.5.0-$mode.apk"
  if ($LASTEXITCODE -ne 0) { throw 'APK packaging/signing verification failed' }
  python3 "$root/nextgen/local_build_state.py" $root $project write
  if ($LASTEXITCODE -ne 0) { throw 'Local build state recording failed' }
} finally { Pop-Location }
