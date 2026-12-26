# Universal Game Intelligence AI

An Android research and practice assistant for analyzing user-authorized, visible game observations. Initial modules: Crash and Spin.

## Current status

Milestone 0 foundation and Milestone 1 application shell are scaffolded. The validated observation model, deterministic descriptive-statistics engine, Crash/Spin historical-analysis modules, and Room-backed local history are implemented. Crash/Spin analysis summarizes recorded values only; it does not predict outcomes. The app now includes a one-shot Android MediaProjection consent flow, a media-projection foreground service, on-device ML Kit text recognition, and reviewable Crash/Spin OCR candidates. The capture/OCR path compiles and its unit tests pass in GitHub Actions CI (run #49). It is not yet validated on a physical Android device; permission, capture timing, rotation, and OEM lifecycle behavior remain release blockers.

## Principles

- Offline-first core.
- Android system consent is required before each one-shot screen capture.
- A single captured frame is processed on-device and is not saved or uploaded by this feature.
- OCR candidates are suggestions; the user must review and save observations manually. Saved entries retain whether their source was manual entry or screen OCR.
- No automatic betting, spinning or cash-out.
- No claims of guaranteed outcomes or hidden RNG discovery.
- Uncertain recognition must be reviewable.
- No screenshots or personal data uploaded without explicit consent.

## Build

Requirements: Android Studio with JDK 17 and Android SDK 35.

Open this folder in Android Studio and allow Gradle sync. Then run:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

This repository currently uses Gradle 8.11.1 in GitHub Actions. A checked-in Gradle Wrapper is still pending; use Android Studio's Gradle tooling or install Gradle 8.11.1 until the wrapper is added.

## Package

`com.ugi.gameintelligence`

## Roadmap

See `DEVELOPMENT_STATUS.md` and `docs/`.
