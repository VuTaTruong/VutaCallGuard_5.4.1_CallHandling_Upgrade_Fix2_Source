# VutaCallGuard 5.4.0 – SMS Category Control (source update)

## Implemented in this source snapshot
- Added independent allow/filter preferences for: mobile carriers, government/public agencies, banks/finance/e-wallets, insurance/health, delivery/logistics, marketing/advertising, and alphanumeric Brandname sender IDs.
- Category switches default to allow. In the SMS category screen, ON means allow/receive notifications for that category; OFF means filter inside VutaCallGuard.
- SMS receiver now passes both sender and body to the category classifier.
- Category matches are evaluated before generic SMS blacklist/unknown/non-contact rules so the selected category switch controls matching messages.
- Existing SMS archive and history behavior is retained.

## Important limitations
- Classification is local keyword/sender-pattern matching. It cannot authenticate that a sender really belongs to a carrier or government agency, and false positives/false negatives are possible.
- With VutaCallGuard not set as Android's default SMS app, Android does not allow it to prevent the original SMS from being stored/displayed by the user's default messaging app. This update only filters VutaCallGuard's own handling/notifications and records the filtered event.
- No default-SMS role was added; the user's existing messaging app remains the default.

## Validation status
- Source edits and archive integrity checked.
- Full Android Gradle build, unit tests, and device tests NOT RUN: this environment has no Android SDK, no system Gradle, and the supplied project archive does not contain `gradle-wrapper.jar`.
- This is an updated source package, not a verified APK/release build.
