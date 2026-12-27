# Privacy Plan and Current Capture Behavior

- Each screen capture starts only after the user taps the capture button and accepts Android's MediaProjection system prompt.
- Capture uses a media-projection foreground service with a visible notification while the one-shot capture/OCR operation is active.
- The current implementation reads one frame, processes it on-device with bundled ML Kit Latin and Devanagari text-recognition models, and promptly releases the projection resources. No OCR cloud service or runtime model download is required for these bundled scripts.
- Captured frames are held in memory only for OCR processing; this feature does not save screenshots or upload frames.
- OCR text and candidate values are shown for user review. Nothing is added to local observation history until the user explicitly presses Save.
- The app does not automate betting, spinning, cash-out or game interaction.
- Do not bypass secure-window protections, authentication or app access controls. Android or another app may block capture of protected content.
- Avoid Accessibility permission and unrelated device permissions.
- Local observation history can be deleted entry by entry. Full local-data deletion controls remain a future task.
- Physical-device verification of permission grant/deny, lifecycle and secure-window behavior is still required before release.
