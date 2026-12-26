# Testing Strategy

## Unit tests
OCR parsing, multiplier parsing, symbol mapping, classification, confidence calibration, statistics, chronological simulation, drawdown and leakage prevention.

## Instrumented/UI tests
Navigation, empty states, onboarding, privacy explanations, permission lifecycle and database migrations.

## Synthetic fixtures
Create fictional Crash and Spin layouts across portrait/landscape, light/dark themes, varied densities, text scaling and deliberately ambiguous OCR cases. Do not use real-money account data as fixtures.

## Release gate
A feature is complete only after relevant tests pass and behavior is verified on a supported device. A successful compile alone does not prove capture or recognition correctness.
