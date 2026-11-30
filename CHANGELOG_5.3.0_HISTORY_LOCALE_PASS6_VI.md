# VutaCallGuard 5.3.0 – History Locale Pass 6

- Localized the blocked-call/SMS history type labels and known policy reason strings for Vietnamese and English display.
- Added display-only formatting for prefix-rule reasons and the dynamic AI risk score suffix.
- Applied the same localized row renderer to the full history screen and filtered search results.
- Kept database values unchanged: filtering, CSV export, backup, restore, and historical records continue using their original stored values.
- Added matching VI/EN Android string resources for all newly translated labels and policy reasons.

Validation:
- All 29 Android XML resource files parse successfully.
- VI/EN string resources: 748 / 748 matching keys; no duplicate keys, empty values, or placeholder mismatches.
- Both history display paths use the shared display-only formatter.
- APK build and device tests were not run: Gradle Wrapper JAR, Gradle CLI, and Android SDK are unavailable in this environment.
