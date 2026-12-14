# GoSwift Data Privacy & Security Architecture

## 1. Local-First Tenet
GoSwift is fundamentally a local-first application. 
- **No Cloud Database**: The application does not utilize Firebase Realtime Database, Firestore, or AWS for primary data storage.
- **SQLite / Room**: All user settings, logged caffeine intake (shots), and preferences are persisted locally on the Android device via standard AndroidX Room and DataStore implementations.

## 2. Health Connect Boundary
GoSwift bridges with Android's Google Health Connect API to sync data.
- **Strict Data Access**: GoSwift requires explicitly granted permissions by the user via the `HealthSync` settings panel. 
- **Read & Write Contracts**: 
  - `WRITE_HYDRATION`, `WRITE_NUTRITION` (Writing estimated water/caffeine logs to Google Fit / Health Connect).
  - `READ_HEART_RATE`, `READ_SLEEP`, `READ_STEPS` (For localized Insights processing).
- **Data Isolation**: Health Connect read records are structurally confined within the `data/health/` module. The app’s architecture explicitly prevents this data from leaking into external network requests. 
- **30-Day Lookback Enforcement**: Queries are hard-clamped to a rolling 30-day window unless the user explicitly grants `PERMISSION_READ_HEALTH_DATA_HISTORY` (bypassing `SecurityException` crashes).

## 3. Privacy Wall & AI Offloading
When users opt-in to the Cloud AI advisory feature, the app implements a structural "Privacy Wall":
- **Sanitized Payload (`SanitizedCaffeineTrendPayload`)**: The data class sent to the AI service is strictly stripped of any biological/physiological identifiers. It transmits only aggregate numeric caffeine metrics (e.g., `dailyConsumedMg = 150`).
- **No Bio-Telemetry Export**: Unit tests statically verify using Kotlin Reflection (`.declaredFields`) that the sanitized payload does not contain properties reflecting HRV, Heart Rate, Sleep, or Steps.

## 4. App Backup Policies
To prevent silent exfiltration or migration of health data to unprotected cloud backups:
- Android manifest strictly enforces `android:allowBackup="false"`.
- Android 12+ `data_extraction_rules.xml` excludes shared preferences and databases from cloud syncs and device transfers.
