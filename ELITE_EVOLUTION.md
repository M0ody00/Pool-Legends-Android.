# Elite Evolution — protected V4.2 baseline
Baseline: elite-v42 / b745449ba32ecd8a8898e1c8cfa3568a630c6232. Verified build run 45815972285, artifact 15115263084. Original APK remains untouched; no engine migration, UI replacement, asset replacement, physics changes, package rename or version bump in tooling-only checkpoint.
Actual baseline build step: 12:02:42.921–12:03:12.654 UTC, approximately 30 seconds including signing and validation. No C++ compiler, CMake, Gradle, Ninja, CPU-specific library or Axmol needed. Adding them would create unnecessary overhead. Original Android Canvas/Java implementation remains authoritative.
## Lanes
- Push to elite-v43: fast-dev, original full ordered interaction test on API30 only; candidate is not a new stable release.
- Manual beta: API29/30/35 full unchanged original verification. 
- Manual stable: all three APIs plus owner signing settings required. No automated release publication. Stable requires physical-device review and explicit visual approval outside CI.
- Manual Elite rapid retest: existing signed APK and full SHA/signature check, no build. Fast-dev uses API30; beta uses all three.
- Source archive cache restores the exact pinned reference APK, still revalidated by original pack_assets.py. No signing secrets cached. No Gradle or ccache because the original builder is pure Java.
- Baseline guard compares actual app, tests, server, build and verifier files with exact V4.2 commit. Guard defaults to on. For reviewed future source changes, dispatch manually with preserve_baseline=false. A new version number and APK identity/signing review will be necessary before release; do not treat this tooling checkpoint as V4.3 game.
## Review and visual QA
Use original evidence artifacts from run 45815972285 (API30 15115762992, API29 15115647801, API35 15115373216). Compare home, clubs, cue list/inspector, match, cue motion, profile, career, tricks, world hub, coach, accessibility and studio against corresponding screenshots from every candidate. Compare same API and resolution. Screens contain animation and state-dependent values; do not impose uncalibrated pixel hashes. No screenshot gate claims visual quality without reviewing images.
Source guard proves no game source changes for this checkpoint. Physical OPPO/EMUI performance, actual sound, user preferences and update over original installation still require testing; ephemeral test keys may not permit in-place upgrade. Original contains optional online features from baseline, not changed here. Future offline-only requirement must be handled as a separate explicitly reviewed feature change.
## Future stages
After protected baseline passes, improve TourView in small scoped commits, preserve rendering and controls, add independent UI modules and optional dev-only local tuning only with reviewed screenshots. Hot reload and full modular refactor not implemented yet. No feature additions before this baseline passes. 
