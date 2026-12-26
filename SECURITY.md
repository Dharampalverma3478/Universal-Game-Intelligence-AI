# Security Plan

- No API secrets in source code, Gradle files, assets or Git history.
- Store user-configured credentials using Android Keystore-backed encryption.
- Prefer a backend proxy for shared provider credentials; never embed a server secret in the APK.
- Validate imported files and all parsed numeric values.
- Redact screen content from logs.
- Keep optional network integrations disabled until configured by the user.
- Review dependency updates and known vulnerabilities before release.
