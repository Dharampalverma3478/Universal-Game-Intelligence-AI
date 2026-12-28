# Universal Game Intelligence AI

An Android research and practice assistant for recording and reviewing user-authorized, visible game observations. Initial modules: Crash and Spin.

## Current status

The app includes local Room-backed observation history, manual entry and deletion, descriptive Crash/Spin statistics, historical resampling demonstrations, chronological walk-forward baseline checks, and CSV backup/restore with duplicate protection.

The one-shot screen analysis flow uses Android MediaProjection consent and on-device ML Kit Latin and Devanagari OCR (bundled models). It retains OCR line geometry and ranks extracted Crash multipliers or Spin numbers using simple context, adjacent-label and screen-position heuristics. OCR suggestions are never silently saved: the user must review a candidate and explicitly save it. These heuristics are not proof of a correct game result and are not a prediction engine.

GitHub Actions runs verify unit tests and debug APK assembly. Room and Compose instrumentation tests run separately on an Android emulator; see the current workflow results before treating a build as release-ready. See [Development Status](DEVELOPMENT_STATUS.md) for the precise milestone and release blockers.

## Privacy and safety principles

- Offline-first core; no paid AI/API provider is required.
- Android system consent is required before each one-shot screen capture.
- A single captured frame is processed on-device and is not saved or uploaded by this feature.
- OCR candidates are suggestions; the user must review and save observations manually.
- No automatic betting, spinning or cash-out.
- No claims of guaranteed outcomes, future predictions or hidden RNG discovery.
- Protected content may be blocked by Android or the source app; the app does not bypass those protections.

See [Privacy](PRIVACY.md), [Architecture](ARCHITECTURE.md), [Testing Strategy](TESTING.md) and [Release Checklist](RELEASE_CHECKLIST.md).

## Build

Requirements: Android Studio with JDK 17 and Android SDK 35.

The CI workflow currently provisions Gradle 8.11.1 and runs:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

A Gradle 8.11.1 Wrapper is checked into the repository. Use `./gradlew` (or `gradlew.bat` on Windows) for reproducible builds.

## Package

`com.ugi.gameintelligence`

## Roadmap

See [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) and the project documentation.
