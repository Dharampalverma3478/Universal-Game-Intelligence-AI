# Release Checklist

## CI and code quality
- [ ] Latest main-branch CI run completes successfully (unit tests, debug APK assembly and artifact upload).
- [ ] Add a checked-in Gradle Wrapper and verify clean checkout build.
- [ ] Review dependency vulnerabilities and update policy.
- [ ] Add Room instrumentation/migration and Compose UI tests.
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
- [ ] Document known OCR limitations and require manual review of every candidate.
- [ ] Supply release signing configuration securely (owner action required).
- [ ] Build and verify a signed release APK/AAB.
- [ ] Complete store listing, privacy policy and Play Store compliance review.
