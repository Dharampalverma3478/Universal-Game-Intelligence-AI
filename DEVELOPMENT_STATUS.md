# Development Status

Last updated: 2026-12-26

## Milestone 0 — Project Foundation
- [x] Android project structure, package identity and Gradle configuration.
- [x] Architecture, privacy, database and testing documents.
- [x] Source repository created and code pushed to GitHub.
- [x] Android CI workflow configured.
- [ ] Dependency vulnerability review.

## Milestone 1 — Local Observation and Analysis
- [x] Kotlin Android application entry point with Jetpack Compose and Material 3.
- [x] Validated Crash/Spin observation model; negative and non-finite values rejected.
- [x] Room-backed local observation history, manual entry and deletion.
- [x] Descriptive statistics and separate Crash/Spin historical summaries.
- [x] Save-in-progress guard against duplicate taps.
- [x] Compact-screen scrolling and fixed-height observation history.
- [x] Unit tests for statistics, observation validation and analysis engines.

## Milestone 2 — One-shot Capture and OCR
- [x] Android MediaProjection system-consent launcher.
- [x] Media-projection foreground service declaration and notification.
- [x] One-frame capture path with prompt cleanup; no screenshot file persistence.
- [x] On-device ML Kit Latin text recognition.
- [x] Conservative Crash multiplier and Spin numeric candidate parsers.
- [x] OCR candidates are reviewable; user must manually save observations.
- [ ] Physical-device permission, capture, rotation and lifecycle verification (requires an Android handset test).
- [ ] Synthetic OCR fixture coverage and ambiguity handling.

## Milestone 3 — Offline Simulation and Historical Evaluation
- [x] Pure Kotlin historical resampling engine with configurable trials and seeded random support.
- [x] User-facing resampling demo and non-prediction explanation.
- [x] Unit tests and debug APK build for the simulator (run #59 success; UI run #61 success).
- [x] Chronological walk-forward historical-mean baseline evaluation.
- [x] Same-timestamp holdout grouping to prevent same-time information leakage.
- [x] User-facing chronological history check with absolute-error summary (run #66 success).
- [ ] Further edge-case and large-history performance testing.

## Milestone 4 — Local Backup and Restore
- [x] Versioned CSV backup codec with input validation.
- [x] Android document picker integration for export and restore.
- [x] Batch repository/Room insert path; imported records receive new local IDs.
- [x] Backup size and record-count limits.
- [ ] Latest CSV tests, full debug APK and import/export flow CI verification pending.
- [ ] Room migration and restore-on-existing-data instrumentation tests.
- [ ] Physical-device document-provider testing.

## Not implemented yet
- Symbol/image recognition and game-specific layout profiles.
- AI provider integrations (optional; not required for the offline core).
- Release signing, accessibility review and Play Store preparation.

## Verification
- GitHub Actions run #55 passed all 21 then-existing unit tests and uploaded a debug APK.
- Simulator engine/tests run #59 passed; user-facing demo run #61 passed.
- Chronological analysis engine run #63 passed; user-facing history check run #66 passed.
- CSV backup/restore code and tests have been added; one early test compile failure was traced to incorrect positional test-fixture arguments and corrected in a later commit. The corrected latest CI result is still pending.
- CI verifies compilation and unit tests, not physical Android capture or document-provider behavior.
- Historical resampling and walk-forward analysis are retrospective descriptions, not forecasts, betting signals, or hidden RNG discovery.

## Next actions
1. Verify latest CSV backup/restore tests and APK build.
2. Review screen-capture callback/lifecycle and OCR resource cleanup.
3. Add synthetic OCR fixtures and ambiguity tests.
4. Add Room migration and physical-device tests.
5. Proceed with symbol/layout recognition only after capture behavior is validated.
