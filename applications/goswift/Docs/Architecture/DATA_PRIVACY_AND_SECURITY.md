# GoSwift Data Privacy & Security Architecture

- **Last Updated:** 2026-12-23
- **Release Target:** `0.1.0-alpha01` (Open Testing)

## 1. Local-First Architecture
GoSwift is engineered as a local-first application with zero required user accounts and zero cloud databases:
- **No Central Backend**: GoSwift does not use Firebase Firestore, Realtime Database, analytics trackers, or advertising SDKs (`AD_ID` is absent from merged release manifests).
- **App-Private Persistence**:
  - Caffeine intake records are stored locally in SQLite via **Room 3** (`androidx.room3` + `BundledSQLiteDriver`).
  - Pharmacokinetic settings, theme preferences, and optional `UserCalculatorProfile` measurements (age, weight, height) are stored locally in **Jetpack DataStore** (`goswift_preferences`).

## 2. Android Health Connect Boundary
GoSwift integrates with Android Health Connect strictly through repositories in `:applications:goswift:data`:
- **Explicit User Authorization**: Zero Health Connect reads or writes occur until the user grants permissions via Android's `PermissionController` contract in **Health Sync** or **Settings**.
- **Declared 8-Permission Foreground Scope**:
  - **Read-Only Wellness Context**: `READ_SLEEP`, `READ_HEART_RATE`, `READ_HEART_RATE_VARIABILITY`, `READ_STEPS`.
  - **Read & Dual-Write Logging**: `READ_NUTRITION`, `WRITE_NUTRITION`, `READ_HYDRATION`, `WRITE_HYDRATION`.
- **No Background or >30-Day Historical Permissions**: `READ_HEALTH_DATA_IN_BACKGROUND` and `READ_HEALTH_DATA_HISTORY` are omitted from `AndroidManifest.xml`.
- **30-Day Lookback Clamping**: `HealthConnectRepositoryImpl.resolveSafeWindow` clamps all read windows to the most recent 30 days so requests never trigger out-of-window `SecurityException` errors.
- **UI Layer Isolation**: Feature modules (`apps/mobile/features/*`, `apps/wear/features/*`) never invoke `HealthConnectClient.getOrCreate`, `readRecords`, `insertRecords`, or `aggregate` directly.

## 3. Structural Privacy Wall (`SanitizedCaffeineTrendPayload`)
GoSwift enforces a compile-time and reflection-tested Privacy Wall around `CaffeineAdvisoryAiService`:
- **Sanitized Numeric Aggregates Only**: `SanitizedCaffeineTrendPayload` contains exclusively six aggregate caffeine numbers (`dailyConsumedMg`, `configuredDailyLimitMg`, `currentEstimatedRemainingMg`, `hoursUntilSleepThreshold`, `intakeCountLast7Days`, `averageDailyMgLast7Days`).
- **Zero Bio-Telemetry or Profile Egress**: Reflection unit tests (`CaffeineAdvisoryAiServiceTest`) and E2E static scans (`scripts/test_goswift_e2e.sh` GSP-040) verify that `SanitizedCaffeineTrendPayload` contains zero Health Connect types (`SleepSummary`, `HrvSample`, `HeartRateSample`, `DailyActivitySummary`) and zero `UserCalculatorProfile` attributes (`ageYears`, `weightKg`, `heightCm`).
- **On-Device Execution**: In `v0.1.0-alpha01`, trend summaries execute locally via `DeterministicAdvisoryFallback`.

## 4. User Data Control, Export & Backup Exclusion
- **In-App Export & Instant Deletion**: Users can export all local caffeine logs as structured JSON (`Settings → Export Caffeine Logs (JSON)`) or permanently wipe local records (`Settings → Delete All Local Logs`, or per-item delete on the Schedule screen), as well as revoke Health Connect access directly from **Health Sync**.
- **Cloud Backup Exclusion**: Both Mobile and Wear OS manifests enforce `android:allowBackup="false"`, `android:dataExtractionRules="@xml/data_extraction_rules"`, and `android:fullBackupContent="@xml/backup_rules"`, excluding `database`, `sharedpref`, and `file` (`datastore/`) domains from unconsented cloud backups and device transfers.
