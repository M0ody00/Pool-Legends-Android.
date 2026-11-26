# Classic Cue Tour — standalone alpha
New private standalone build of the existing native Android player, for Ahmed Nasr (independent project owner; original art/audio © Geewa). Based on the user's stated authorization to use the original assets. No claims of original Geewa ownership.
The full original 1.5.9 asset tree (1960 files, 269 HD cue images, all seven room atlases, 7 music tracks, 17 sound effects, original config, languages and fonts) is bundled inside the APK. Exact reference SHA256 is pinned; all packaged asset bytes checked. Legacy DEX/native libraries are excluded and original Lua is not executed. No source app, import action, network, or storage permission is required at runtime.
All seven rooms and cue sprites selectable locally, CPU, practice, two-player, 8/9-ball and simplified snooker. This is not a full faithful port: Java simulation uses selected original configuration constants (linear damping 0.6, ball restitution 0.9); the original Cocos2d-x/Box2D C++ gameplay and server code are not available. Interface and room composition are independent. Bundled assets do not imply every original feature is implemented.
Build: Android SDK 35 / build-tools 35.0.1, Java 17, python3; set RUNNER_TEMP. bash tools/build.sh. To build without downloading use python3 tools/pack_assets.py /path/to/exact/original.apk and place the verified source at work/reference.apk before build. Exact matching SHA only. Do not republish or redistribute outside the licensed scope. Private CI artifact ZIP is gated on original-bundle install/launch, all cue/room/audio asset checks, selecting final cue, shot, and same-signer update on API29/30/35. Physical OPPO F11 and Huawei Nova 7 remain untested. Stable owner signing key required for production updates.

## 1.1 compatibility build
New package `com.ahmednasr.cuetour.elite` to avoid signature conflicts with prior builds. Target API 30, minimum API 23. All original assets preserved. Test signing still ephemeral unless owner secrets configured. No device-specific installation guarantee. Extract ZIP fully before opening APK with the system Files app. Clean install, same-key update, uninstall/reinstall tested on disposable Android emulators. Physical OPPO F11 ColorOS package installer not available in CI.

1.2 compact: read graphics from installed APK directly; stream stored MP3 via file descriptor, no duplicate archive or audio file extraction. Package identity new. APK installs internally. Space must still satisfy Android system reserve. No physical ColorOS verification.

1.3 interactive: original UI textures, large cue and room previews, carousel swipe, explicit USE, local (not official original) cue ratings applied to power/spin/guide, right-side vertical power and spin ball, menu and match audio. Wide screens use adaptive game layout. Actual device sound output remains to be verified.

1.3 rendering fix: balance Canvas stack for conditional modal and board. Require a completed frame, live process, power change low/high, nonzero spin, actual shot parameters and strike playback; cushion sound uses rail collision counter. Original assets retained. Test logs prove playback API requests, not audible output on physical phones.

API 35 runner reliability: observed AOSP Quickstep launcher ANR dialog consuming all touches while game remained alive. Stop the emulator launcher before launch, require actual game window focus before each injected input, recover only specifically identified third-party-to-game launcher ANR, never ignore game crashes or unrelated error windows. Keep same full ordered gameplay evidence and install/reinstall gates on APIs 29/30/35.

Ultimate 2.0 development branch: original room art, scrollable cues with search/sort/favorites, in-match cue switch, pull-release on left (mirrored option), spin, timer, HUD, return channel, profile and local XP, career and trick shots, save/resume, frame replay, audio controls and performance settings. Local cue ratings are not official; independent simulation. Requires runtime validation before release.

World preview: flat cloth, direct cue list, calibrated slide/roll physics, substepping, master/music/effects sliders, sensitivity settings. Fixed-step deterministic tests and stress cases. Offline only until a real backend is deployed; not a commercial release.

World offline systems: seven city stages, quick fire, no-guide CPU, daily and lucky shots, six training setups, custom ball arrangement, offline coins/cue upgrades, match history, achievements and replay speed. Virtual economy only; no purchases, no external service. Online service still needs implementation and deployment.

Android online client: explicitly configured HTTPS server, friend rooms, quick pairing, reconnect using private seat token, server-validated shots and synchronized snapshots. Local loopback allowed only for development. Server protocol regression tests are included; no public server or account/leaderboard infrastructure deployed.

Polish: vector buttons instead of blurry legacy buttons, adaptive aiming, interpolated render positions, an 85 ms cue stroke, visible number rotation and additional high-speed collision, cushion, follow/draw, and break-eight tests.

World account UI includes register/recover, explicit secure recovery-key copy, per-server Elo/weekly leaderboards, and explicit cloud backup/restore of local progress. A real Android-to-loopback-server integration regression is included in the emulator matrix. A public production hosting deployment and load/security review are still required.

Champion development branch: original room cloth colors sampled from source atlas center (no tiled grid), original frame assets retained; aspect-safe clipped cue catalog; in-match options, direct tap aim, draggable arrow, aim lock, safe pull cancellation and practice-only pinch zoom. Separate package preserves World 3.0 install. Not a commercial release.

Champion experiments: local called 10-ball, simplified shared-cue 3-cushion, survival, offline geometry coach, elevation/jump and swerve approximation, local best-of score, equal equipment setting, cloth presets, accessibility, partial Arabic key labels. 800 additional short deterministic shot assertions. Experimental modes are not certified federation rules. Advanced stroke simulation is practice-only; standard online physics stays unchanged.

Creative Studio adds local custom cloth and cue tint, profile sharing, validated challenge import/export, UK-style red/yellow layout with simplified 8-ball rules, local rotating teams, local knockout rounds, custom shot clock, and experimental MP4 overhead replay via Android's H.264 encoder and user-chosen document. Device codec compatibility and all new screens still require runtime testing. No public posting is automated.

See RELEASE_READINESS.md for production gates. Private preview is not a commercial launch. Frame sample logging records actual render timing for QA rather than claiming a fixed frame rate.

4.1 UX polish: single match options menu, direct cue collection even during motion/CPU turn (offline freezes, online continues), persistent per-shooter pocket ownership with server ledger, no blue aiming arrow, alpha-trimmed aspect-safe cue rendering, full-detail inspector with tip/grip zoom and equipped-cue comparison, subtle animated highlight, cue equip feedback and safer aim gestures. Wide cue ornaments retain aspect ratio; inspector provides more room. Separate package preserves 4.0. Public hosting remains absent.

Follow-up: any-cue comparison selector, dead-zone gesture reset, final-position power calculation, explicit first placement of ball-in-hand followed by direct aiming, safe touch handling during cue stroke, legacy-server ledger fallback (unknown older pots not guessed).

4.2 Elite: opening-only white drag left of head string; normal foul ball-in-hand preserved; training layouts exempt. Shaded pockets and rail diamond sights, two prediction arrows (object direction and approximate cue-ball spin deflection), extra guide for powerful cues outside ranked matches, no cue name on the lower match HUD, automatic spin apply on release, wide menu layout with corrected image proportions, reorganized lobby, original vector juggling-eight mascot. Separate package retains 4.1; no production server deployment.
