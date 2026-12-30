# Happyace Casino Integration Audit

Date: 2026-12-30
Target APK supplied by the project owner: `Happyace Casino.apk`

## 1. Confirmed APK facts

Static archive inspection (the APK was not installed or executed):

- APK size: approximately 7.59 MiB.
- ZIP entries: 477.
- DEX files: `classes.dex` and `classes2.dex`.
- Native library entries include `libsigner.so` for ARM 64-bit, ARM 32-bit, x86 and x86_64.
- Assets include `assets/cocos2d/cocos2d-js-min.959d6.js`.
- DEX strings include app/webview classes such as `AgentWebView`, `WebViewActivity`, and the identifier `HappyaceCasinoSC11k`.
- WebSocket library symbols are present in DEX strings. This only establishes that WebSocket-related code/dependencies are packaged; it does not prove which live endpoints or game protocol the app uses.

This is static evidence only. The APK has not been decompiled with a full Android toolchain, installed, run, or network-inspected. No server protocol, RNG design, game fairness mechanism, or hidden next-round result is known.

## 2. Existing UGI capabilities confirmed on `main`

- Android MediaProjection-based user-consented capture service.
- Continuous frame sampling at a 1.5-second interval while the session is active.
- On-device ML Kit Latin and Devanagari OCR with bounding rectangles.
- Generic Crash/Spin number candidate extraction and local Room history.
- Floating observer overlay that currently displays recognized OCR text.
- Capture frames are transient; the current implementation does not save or upload screenshots.
- Candidate observations are presented for user review before they are stored.

## 3. Integration gaps

The existing implementation is a general observer, not yet a Happyace-specific round intelligence system.

Not yet implemented or verified:

1. A Happyace screen/layout profile and game-state classifier.
2. Round lifecycle tracking (idle, countdown/start, live multiplier, terminal result, next round).
3. De-duplication and confidence handling across repeated OCR frames.
4. A structured live event stream from capture/OCR to the observer panel.
5. A validated remote-device pairing/transport path. The current repository implements a same-device floating observer; a second-device design must not be assumed.
6. Physical-device testing with Happyace open, including the Android capture chooser, rotation, backgrounding, overlay permission and OEM battery restrictions.
7. A statistically valid evaluation of any next-round estimate against chronological holdout data.

## 4. Proposed implementation sequence

### Milestone A — Reproducible screen evidence

Collect owner-approved, non-sensitive screenshots or short screen recordings of:
- game lobby / idle state;
- round countdown or start;
- multiplier increasing during a live round;
- terminal crash/result;
- recent-round history.

Avoid account identifiers, balances, payment details, personal data, or credentials. Do not attempt to bypass TLS, app protections, authentication, or server access controls.

### Milestone B — Happyace adapter

Implement a game-specific adapter over the existing generic OCR geometry:
- normalize visible multiplier tokens;
- identify candidate labels and screen regions from supplied evidence;
- represent each frame as structured evidence with timestamp and confidence;
- reject ambiguous candidates instead of silently saving them.

### Milestone C — Round state machine

Add deterministic, unit-tested transitions for:
- WAITING
- ROUND_STARTING
- ROUND_LIVE
- ROUND_FINISHED
- UNKNOWN

Require repeated or corroborating evidence before changing state. Keep raw OCR evidence and confidence so false transitions can be diagnosed.

### Milestone D — Live observer

Show current state, latest recognized multiplier/result, last completed rounds, OCR confidence and capture freshness. Keep a clear STOP control and preserve Android's user-visible screen-capture consent.

### Milestone E — Statistical evaluation

Report descriptive distributions and calibrated uncertainty from observed history. Use chronological walk-forward evaluation and compare estimates with simple baselines. Never describe retrospective fit as proof of future predictability.

If the game uses independent server-side randomness, previous visible outcomes alone cannot reveal the next outcome. The app must display "insufficient evidence" rather than manufacture a prediction.

## 5. Android capture requirements

The current Android implementation declares the MediaProjection foreground-service type and permission. For modern Android versions, the user must grant screen-capture consent before the foreground service starts and the projection is obtained. Re-check the current official Android requirements whenever the target SDK changes.

Reference: https://developer.android.com/develop/background-work/services/fgs/service-types#media-projection

## 6. Current verification status

Repository Actions at the time of this audit:
- Android CI run #201 on `main`: completed successfully.
- Android Instrumented Tests run #81 on `main`: completed successfully.

These CI results do not verify Happyace compatibility or physical-device screen capture. No Happyace-specific implementation or prediction accuracy is claimed by this audit.

## 7. Immediate next gate

Before writing hard-coded game-specific parsing rules, obtain representative screenshots/recordings of the five visible states listed in Milestone A. Then implement the adapter and round state machine with synthetic fixtures derived from those screens.
