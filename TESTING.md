# Testing Strategy

## JVM unit tests
- OCR parsing, multiplier parsing, structured OCR geometry and candidate ranking, including Devanagari digits and Hindi result-context labels.
- Statistics, observation validation, Crash/Spin analysis.
- Historical resampling and chronological backtesting, including same-timestamp leakage prevention.
- CSV codec, bounded input, duplicate restore handling and capture-result storage.
- Run with `gradle testDebugUnitTest`.

## Android instrumentation tests
- Room in-memory database: insert, observe, delete, ordering and game-type filtering.
- Compose main-screen smoke test: key actions, capture entry point, backup controls and historical disclaimer.
- Run on an Android emulator with `gradle connectedDebugAndroidTest`.
- Workflow: [Android Instrumented Tests](.github/workflows/android-instrumented.yml).

## Synthetic OCR fixtures
Create fictional Crash and Spin layouts across portrait/landscape, light/dark themes, varied densities, text scaling and deliberately ambiguous OCR cases. Include adjacent labels, account/balance numbers, repeated numbers and missing geometry. Do not use real-money account data as fixtures.

## Physical-device verification
Emulator instrumentation does not replace physical-device testing. Verify MediaProjection consent grant/denial, capture behavior, pixel stride/row stride, rotation, lifecycle interruption, secure-window handling and common document providers on actual supported devices.

## Release gate
A feature is complete only after relevant tests pass and behavior is verified on a supported device. A successful compile alone does not prove capture or recognition correctness. OCR suggestions always require manual review; heuristics are not outcome predictions.
