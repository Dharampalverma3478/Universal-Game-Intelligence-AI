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

## Milestone 2 — One-shot Capture and OCR
- [x] Android MediaProjection system-consent launcher.
- [x] Media-projection foreground service declaration and notification.
- [x] One-frame capture path with prompt cleanup; no screenshot file persistence.
- [x] On-device ML Kit Latin text recognition.
- [x] Conservative Crash multiplier and Spin numeric candidate parsers.
- [x] OCR candidates are reviewable; user must manually save observations.
- [x] Latest capture/OCR integration CI build and unit tests (GitHub Actions run #49, all steps successful).
- [ ] Physical-device permission, capture, rotation and lifecycle verification (requires an Android handset test).
- [ ] Synthetic OCR fixture coverage and ambiguity handling.

## Not implemented yet
- Symbol/image recognition and game-specific layout profiles.
- Simulation engine and chronological backtesting.
- AI provider integrations.
- Export/restore and data migration tests.
- Release signing, accessibility review and Play Store preparation.

## Verification
- Earlier CI builds verified the Room-backed manual history and parser changes.
- Latest capture/OCR integration CI run #49 passed: unit tests, debug APK assembly and artifact upload. This verifies compilation and unit tests, not real-device capture.
- A successful CI build does not replace physical-device testing.
- Do not claim game outcome prediction or hidden RNG discovery.

## Next actions
1. Add synthetic OCR fixtures and parser ambiguity tests.
2. Test Android permission grant/deny, one-frame capture, timeout, app rotation and service interruption on a physical device.
3. Add Room migration and export/restore tests.
4. Continue with symbol/layout recognition only after capture is verified.
