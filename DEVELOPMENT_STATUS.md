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
- [x] Validated Crash/Spin observation model.
- [x] Room-backed local observation history, manual entry and deletion.
- [x] Descriptive statistics and separate Crash/Spin historical summaries.
- [x] Unit tests for statistics and analysis engines.
- [x] Save-in-progress guard against duplicate taps.
- [x] Compact-screen scrolling and fixed-height observation history.

## Milestone 2 — One-shot Capture and OCR
- [x] Android MediaProjection system-consent launcher.
- [x] Media-projection foreground service declaration and notification.
- [x] One-frame capture path with prompt cleanup; no screenshot file persistence.
- [x] On-device ML Kit Latin text recognition.
- [x] Conservative Crash multiplier and Spin numeric candidate parsers.
- [x] OCR candidates are reviewable; user must manually save observations.
- [ ] Physical-device permission, capture, rotation and lifecycle verification (requires an Android handset test).
- [ ] Synthetic OCR fixture coverage and ambiguity handling.

## Milestone 3 — Offline Simulation
- [x] Pure Kotlin historical resampling engine (bootstrap-style, sampling recorded values with replacement).
- [x] Configurable trial count, deterministic random injection for repeatable tests.
- [x] Input validation and explicit non-prediction semantics in the engine documentation.
- [ ] Unit tests and debug APK verification for the new simulator (CI run pending).
- [x] User-facing resampling demo button, summary display and non-prediction explanation (CI verification pending).
- [ ] Chronological backtesting with leakage-safe date boundaries.

## Not implemented yet
- Symbol/image recognition and game-specific layout profiles.
- AI provider integrations (not required for offline core).
- Export/restore and Room migration tests.
- Release signing, accessibility review and Play Store preparation.

## Verification
- GitHub Actions run #55 passed all 21 then-existing unit tests, assembled the debug APK, and uploaded the artifact.
- Simulator engine, five unit tests and the first user-facing demo screen were added after run #55; the newest CI checks are pending.
- A successful CI build does not replace physical-device testing.
- Historical resampling is an educational description of the recorded dataset, not a forecast, betting signal, or hidden RNG discovery.

## Next actions
1. Verify the new simulation tests and debug APK in CI.
2. Review screen-capture callback/lifecycle and OCR resource cleanup.
3. Add synthetic OCR fixtures and ambiguity tests.
4. Add export/restore and Room migration tests.
5. Proceed with symbol/layout recognition and user-facing simulation only with clear validation and non-prediction wording.
