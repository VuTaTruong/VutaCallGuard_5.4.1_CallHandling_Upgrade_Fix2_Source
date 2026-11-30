# Pass 6 audit – saved history localization

## Scope
Blocked-call/SMS history display and filtered history search results in `MainActivity`.

## Changes
- Added `historyKindLabel`, `historyReasonLabel`, and `historyRowText` display helpers.
- Translated stored `CUỘC GỌI` / `SMS` labels and known static policy reasons using Android locale resources.
- Kept prefix values and risk scores dynamic while translating their surrounding labels.
- Reused the formatter in both full history and search result renderers.

## Data integrity
No migration or database write was added. `SpamStore.historyRows`, `searchHistory`, `exportCsv`, `exportJson`, and `restoreJson` remain unchanged. Stored historical values therefore remain stable and searchable/exportable in their original form.

## Validation and limits
- XML parse: 29/29 passed.
- Locale resource keys: 748/748 aligned; duplicate/empty keys: 0; placeholder parity errors: 0.
- No Android build or device execution was possible in the current environment. This is a source/resource audit, not a successful APK build claim.
