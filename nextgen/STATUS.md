# Axmol migration, V5.0 preview (not V6.0)
Pinned Axmol v2.11.2 commit 41aae3f0b83876cea626ac7d2bc0d792c8e8f1b5. New GPU scene, generated 2.5D assets and offline Java physics bridge. Existing offline V4.2 UI retained as compatibility activity. New package, no migration of preferences from installed V4.2. Network permission removed. No multiplayer work.
Gates: actual compilation, signed arm64 + x86_64 APK, native UI smoke test on APIs 29/30/35. Full parity pending: cue collection and upgrades in native UI, all custom modes, replay/video, complete official rules, original audio integration, AI coach display, adaptive AI, shadows/shader pipeline, genuine 3D/PBR, cinematic cameras, dynamic room art, scalable performance on physical OPPO and Huawei, localization and accessible touch, save of full mid-shot state. V6.0 must not be tagged until these are tested. Assets are generated or previously supplied; rights verification required before external commercial release.

Follow-up: native collection of all 269 alpha-cropped cue assets, local cue selection/preferences and stat-based force/aim/spin; seven generated table styles; original room music; geometric coach hint, 3-cushion/local 9-ball/practice mode. Native upgrades/favorites and all other legacy features still pending. No online entry in classic world hub.

## V5.1 integration candidate (unverified)
Native graphics/difficulty/room/guide/music preferences, local cue favorites and filtered navigation, release-outside-power-lane cancellation, in-process live resume and settled-shot checkpoints; finished matches clear the old checkpoint. Cold restart during a shot restores the prior settled state, not mid-shot velocity. Changes require CI compilation and runtime checks; do not label as V6.0. No online work.

## V5.2 visual/mode candidate (unverified)
Distinct unnumbered snooker colors/red balls and yellow/red/white carom set, pocketless carom room variants, a live power meter, and accurate score display for snooker/carom. All are 2.5D rendered textures, not real-time 3D. Native rendering and runtime checks pending.

## V5.3 integration candidate (unverified)
Fixed observed Axmol clampf ambiguity; modern table-backed lobby and training academy, bounded last-shot frame playback at 0.5x/1x with gentle camera zoom, local five-level cue upgrades with non-purchasable credits and bounded player-skill adjustment to CPU difficulty. Existing legacy features stay available through compatibility screens. Replay is RAM-only, overhead 2.5D, capped at 900 samples; no MP4 export in native view. No real 3D/PBR in this candidate. Build and device verification pending.

## V5.4 3D showcase candidate (unverified)
Generated native indexed OBJ table, rails, legs, felt, balls and pocket geometry, with procedural textures, separate perspective camera, orbit control, and actual frame-based 3D replay. Lobby and overhead gameplay remain compatible 2.5D. This is a mesh showcase, not real-time PBR or full 3D interactive gameplay. Mesh loading and device performance require testing. No V6.0 release tag until gates pass.

QA follow-up: build now validates generated OBJ indices/UV/normals and texture dimensions. Emulator smoke requires mesh load marker in 3D arena, actual settled shot, replay entry and 3D replay load. Screenshots are collected; markers establish initialization, not visual fidelity or physical-phone performance. Prior compiler failure was clampf ambiguity; local helper renamed cueClamp. New builds still pending.

## V5.4.1 packaging repair (pending CI)
Runs 45830080577, 45830248888 and 45830360187 compiled both native ABIs successfully; final packaging script rejected unsigned release APK. Latest mesh check passed 6 models / 53 textures. Corrected release selection by actual dual-ABI payload, copy of root asset manifest, zipalign and apksigner with owner secrets or ephemeral test key, signature/manifest/hash/audio/cue validation and regression tests. No APK is verified until CI build and emulator matrix pass. Ephemeral keys require a clean install across builds; stable owner key is needed for upgrades. No physical device verification or V6.0 release claim.

## V5.4.2 runtime repair (pending CI)
Run 45837424771 produced a verified signed universal APK, installed and launched on API 29/30/35; API29/30 reached shot settlement then timed out opening replay, API35 timed out entering the 3D arena. Confirmed code race: the next CPU shot clears the replay buffer and the replay button rejects moving state. Separate in-progress recording from completed replay, permit replay with simulation paused even during CPU shot, record real button hits and mesh failure details, report actual GLSurfaceView bounds and use them in smoke. Set targetSdk 34 for sideload preview to avoid enforced edge-to-edge while retaining compile SDK 36. These are fixes/hypotheses pending runtime verification, not evidence of device compatibility. Prior APK remains downloadable as an unverified candidate. No V6.0 tag.
