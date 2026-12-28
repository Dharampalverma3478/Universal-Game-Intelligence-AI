# Privacy Plan and Current Capture Behavior

- Live observation starts only after the user taps the observer button, grants Android's display-over-other-apps permission, and accepts Android's MediaProjection screen-sharing prompt.
- Android displays a persistent foreground-service notification while live observation is active. A floating UGI panel remains visible above other apps and provides an explicit Stop control.
- During the active session, UGI samples the shared screen at a throttled interval (about every 1.5 seconds) and runs bundled ML Kit Latin and Devanagari text recognition on-device.
- Each sampled frame is held in memory only for OCR processing and then released. Screenshots are not written to storage or uploaded. OCR text is displayed in the floating panel and in the app for review.
- Nothing is added to local observation history until the user explicitly saves a reviewed value.
- The user can stop observation from the floating panel or Android's screen-sharing controls/notification. Stopping releases the projection, virtual display, image reader, bitmap and OCR resources.
- The app does not automate betting, spinning, cash-out or game interaction.
- Do not bypass secure-window protections, authentication or app access controls. Android or another app may block capture of protected content.
- Avoid Accessibility permission and unrelated device permissions.
- Local observation history can be deleted entry by entry. Full local-data deletion controls remain a future task.
- Emulator build/instrumentation and physical-device verification of overlay permission, screen-sharing consent, app switching, stop behavior, lifecycle, battery impact and secure-window behavior are required before release.
