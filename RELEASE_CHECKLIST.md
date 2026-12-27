# Release Checklist

## CI and code quality
- [ ] Latest main-branch CI run completes successfully (unit tests, debug APK assembly and artifact upload).
- [x] Generate and check in the Gradle Wrapper through the bootstrap workflow; wrapper verification and clean project build passed on `main`.
- [ ] Review dependency vulnerabilities and update policy.
- [x] Implement Room instrumentation tests for CRUD, ordering, game-type filtering and persistence, plus Compose UI smoke/mode-switch tests; the PR-head emulator run passed. A post-merge run exposed a separate APK-verifier timeout and is being hardened.
- [ ] Add Room migration tests when a future schema version introduces a migration.
- [ ] Review error handling, lifecycle cleanup and large-history performance.

## Physical-device verification
- [ ] Install and launch on supported physical Android device(s).
- [ ] Verify MediaProjection consent grant, denial and cancellation.
- [ ] Verify one-shot frame capture, pixel stride/row stride conversion and prompt resource cleanup.
- [ ] Verify rotation, display-size changes, timeout and interrupted-service behavior.
- [ ] Verify secure-window content is not bypassed and capture failures are explained.
- [ ] Verify CSV export/restore using common document providers.
- [ ] Verify offline operation after installation.

## Privacy, accessibility and security
- [ ] Confirm privacy disclosures match actual implementation.
- [ ] Confirm no secrets or private user data are included in the repository or APK.
- [ ] Review local data deletion and backup/restore disclosures.
- [ ] Accessibility review: screen reader labels, focus order, contrast and large text.
- [ ] Verify permissions are minimal and justified.

## Distribution
- [x] Document OCR limitations and require manual review of every candidate. Bundled Latin and Devanagari models are included; recognition remains heuristic and unverified until the user reviews each candidate.
- [ ] Supply release signing configuration securely (owner action required).
- [ ] Build and verify a signed release APK/AAB.
- [ ] Complete store listing, privacy policy and Play Store compliance review.
