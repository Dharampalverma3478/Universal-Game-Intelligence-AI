# Development Status

Last updated: 2026-12-26

## Milestone 0 — Project Foundation
- [x] Android project structure, package identity and Gradle configuration.
- [x] Architecture, privacy, database and testing documents.
- [x] Source repository created and code pushed to GitHub.
- [x] Android CI workflow configured.
- [ ] Dependency vulnerability review.
- [ ] Checked-in Gradle Wrapper (CI currently provisions Gradle 8.11.1 directly).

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
- [x] Structured OCR lines with source-frame bounding rectangles.
- [x] Crash multiplier and Spin numeric candidate extraction.
- [x] Context and screen-position heuristics rank candidates; adjacent OCR-line labels are considered when the value line has no label.
- [x] Synthetic OCR fixtures cover multiple text styles, repeated values, account-number exclusions, missing geometry and adjacent labels.
- [x] OCR candidates remain visible for user review; the user must explicitly save an observation.
- [ ] Physical-device permission, capture, rotation, pixel-stride and lifecycle verification (requires Android handset testing).
- [ ] Broader multilingual OCR and symbol/image recognition.
- [ ] More representative synthetic layouts and false-positive evaluation.

## Milestone 3 — Offline Simulation and Historical Evaluation
- [x] Pure Kotlin historical resampling engine with configurable trials and seeded random support.
- [x] User-facing resampling demo and non-prediction explanation.
- [x] Unit tests and debug APK build for the simulator.
- [x] Chronological walk-forward historical-mean baseline evaluation.
- [x] Same-timestamp holdout grouping to prevent same-time information leakage.
- [x] User-facing chronological history check with absolute-error summary.
- [ ] Further edge-case and large-history performance testing.

## Milestone 4 — Local Backup and Restore
- [x] Versioned CSV backup codec with input validation.
- [x] Android document picker integration for export and restore.
- [x] Batch repository/Room insert path; imported records receive new local IDs.
- [x] Backup size and record-count limits.
- [x] Exact duplicate detection against existing records and within an imported backup.
- [x] Unit tests for codec, bounded reads, duplicate handling and capture-result storage.
- [ ] Room migration and restore-on-existing-data instrumentation tests.
- [ ] Physical-device document-provider testing.

## Not implemented yet
- General visual/symbol recognition and game-specific layout profiles.
- Multilingual OCR beyond the currently configured ML Kit Latin recognizer.
- AI provider integrations (optional; not required for the offline core).
- Release signing, accessibility review and Play Store preparation.
- Automated UI/instrumentation test suite.

## Verification
- GitHub Actions run #109 passed unit tests, debug APK assembly and artifact upload for commit `a47a692`.
- Runs #110–#112 cover adjacent-label OCR ranking and its synthetic test fixture; run #112 passed unit tests, debug APK assembly and artifact upload steps at the time of this update. Workflow finalization is tracked separately.
- Earlier CI runs verified statistics, analysis, simulation, backtesting, CSV backup/restore and duplicate-handling tests.
- CI verifies compilation and JVM unit tests, not physical Android capture, Room instrumentation or document-provider behavior.
- Historical resampling and walk-forward analysis are retrospective descriptions, not forecasts, betting signals, or hidden RNG discovery.
- OCR context and position scores are heuristics only. They do not establish that a detected number is the true game outcome; manual review remains required.

## Next actions
1. Complete CI verification for the latest OCR changes and keep the repository status aligned with verified results.
2. Add/verify a checked-in Gradle Wrapper and review dependency/security configuration.
3. Add Room migration/instrumentation and UI tests.
4. Perform physical-device capture, rotation, lifecycle and document-provider tests.
5. Evaluate broader visual/symbol recognition only after the capture pipeline is verified on supported devices.
6. Complete accessibility, privacy and release-signing review before any production release.
