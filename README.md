# Universal Game Intelligence AI

An Android research and practice assistant for analyzing user-authorized, visible game observations. Initial modules: Crash and Spin.

## Current status

Milestone 0 foundation and Milestone 1 application shell are scaffolded. The validated observation model, deterministic descriptive-statistics engine, and initial Crash/Spin historical-analysis modules are implemented with unit tests. These modules summarize recorded values only; they do not predict outcomes. Screen capture, OCR, database persistence, game-specific screen parsers, simulations and AI providers are **not implemented yet**.

## Principles

- Offline-first core.
- Explicit user consent for any future screen capture.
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

The Gradle wrapper is not included in this initial scaffold. Generate it from Android Studio or with a locally installed Gradle 8.11.1:

```bash
gradle wrapper --gradle-version 8.11.1
```

## Package

`com.ugi.gameintelligence`

## Roadmap

See `DEVELOPMENT_STATUS.md` and `docs/`.
