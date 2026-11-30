# VutaCallGuard 5.0.6 — Theme Contrast & Protected Deletion

- Switched app dialogs to AppCompat AlertDialog so the DayNight theme is applied consistently.
- Strengthened explicit light/dark text and input colors; light surfaces use dark text and dark surfaces use white text.
- Increased the administrator PIN limit from three to five failed attempts; remaining attempts are shown, followed by a temporary lockout.
- Added fresh administrator authentication before deleting blocked history and saved archives.
- Added separate delete confirmations for saved call records, saved SMS, and bulk deletion.
- Added success/failure feedback after deletion.
- Kept the existing PBKDF2 PIN hashing, biometric authentication, AES-GCM backup encryption, and data storage mechanisms.
- Android ordinary apps cannot enforce a custom PIN inside the operating system's uninstall flow. A Device Owner / managed-device deployment is required for enforceable uninstall restrictions; this build does not claim otherwise.

Validation: source/XML and ZIP integrity checked. Android Gradle build and device rendering were not run because the project ZIP does not include the Gradle wrapper scripts and Gradle is not installed in the execution environment.
