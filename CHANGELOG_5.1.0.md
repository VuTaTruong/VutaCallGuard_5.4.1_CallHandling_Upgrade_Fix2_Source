# VutaCallGuard 5.1.0 — Usage & Call Analytics

## Added
- Usage Access integration using Android UsageStatsManager.
- Daily, 7-day and 30-day usage summaries, per-app foreground time and app foreground-entry counts.
- Device unlock count from Android keyguard usage events where exposed by the OS.
- Night-use estimate for 22:00–06:00 based on foreground activity events.
- Call analytics from the system Call Log: incoming, outgoing, missed, blocked, connected duration, average duration and per-number grouping.
- Daily usage trend data.
- PDF report export and Excel-compatible UTF-8 CSV export.
- Optional daily usage threshold notification monitored by WorkManager.
- Local daily aggregate snapshot table.

## Data and privacy
- Existing SQLite tables and user records are retained. Database version 4 migrates to version 5 by adding `usage_daily`; no existing table is dropped.
- Raw UsageEvents and call-log rows are queried from Android and are not copied wholesale into the app database. Only daily aggregate counters are stored locally.
- Usage Access must be enabled manually in Android Settings. Call statistics require the runtime READ_CALL_LOG permission.
- App usage totals are estimates provided by Android and may differ from Digital Wellbeing or OEM dashboards. VoIP calls (Zalo, Messenger, etc.) are not included in the normal system call log.
- The usage threshold feature sends a reminder; it does not forcibly block or limit other apps.

## Build validation
- Source archive integrity and XML well-formedness checked.
- Full Android Gradle build could not be run in this environment because the project has no `gradlew` launcher/wrapper JAR and no installed Gradle/Android SDK. Do not treat this source package as a verified APK build until built with Android Studio/Gradle.
