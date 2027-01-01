# Google Play Data Safety Form Answers

**Last Updated:** 2026-12-25
**Target Release:** `v0.1.0-alpha01` (Mobile `versionCode = 1001`, Wear OS `versionCode = 2001`)

1. **Does your app collect or share any of the required user data types?**
   **No.** GoSwift is a local-first application that stores and processes user logs, preferences, optional Reference Limit Calculator inputs (age, weight, height), and Health Connect records exclusively on the user's own devices.
   - Caffeine, water, and meals logged on the watch are sent to the user's paired phone, and the phone sends recent logs plus the caffeine limit, half-life, sleep threshold, water goal, units, and vibration setting to the watch, through Google's Wear OS Data Layer. The body profile and other Health Connect data are not sent. If Bluetooth is unavailable this may be relayed by Google's servers with end-to-end encryption, so it is not readable by ZoeWave or Google.
   - In `v0.1.0-alpha01` Open Testing, the 7-day trend summary runs **100% on-device** (`DeterministicAdvisoryFallback`) with zero network transmission.
   - Even when an optional future Cloud AI provider is bound, a compile-time `SanitizedCaffeineContext` Privacy Wall restricts payloads to anonymous numeric caffeine aggregates (stripped of PII, account identifiers, calculator profile fields, and all Health Connect records). Because no personal, identifiable, or Health Connect data is transmitted off-device, GoSwift does not "collect" or "share" required user data types under Google Play's Data Safety definition.

2. **Is all of the user data collected by your app encrypted in transit?**
   **Yes / N/A (No data collected).** Network cleartext traffic is disabled (`usesCleartextTraffic="false"` in release), and any future opt-in Cloud AI request operates strictly over TLS/HTTPS.

3. **Do you provide a way for users to request that their data be deleted?**
   **Yes.** Because GoSwift stores data exclusively on-device with Android cloud backups disabled (`android:allowBackup="false"` and explicit `database` + `datastore/` exclusion rules), users have immediate self-service deletion:
   - **In-App One-Tap Wipe:** Open **Settings → Delete All Local Logs** to permanently erase all local Room caffeine, water, and meal logs.
   - **Per-Entry Deletion:** Delete individual caffeine entries directly from the **Schedule** timeline.
   - **System Storage Wipe / Uninstall:** Clear app storage in **Android Settings → Apps → GoSwift → Storage & cache → Clear storage**, or uninstall GoSwift to permanently remove both the SQLite database and Jetpack DataStore preferences.

## Data Types (On-Device Processing Summary)
- **Health info (Health Connect — Sleep, Heart Rate, HRV, Nutrition, Hydration):** Processed On-Device only. Never transmitted off-device. Never shared with third parties. Purpose: App functionality.
- **Fitness info (Health Connect — Steps):** Processed On-Device only. Never transmitted off-device. Never shared with third parties. Purpose: App functionality.
- **Optional Calculator Profile (Age, Weight, Height in Jetpack DataStore):** Stored On-Device only (`files/datastore/goswift_preferences.preferences_pb`, excluded from cloud backup). Used solely on-device to compute an informational weight-based daily caffeine reference limit. Never transmitted off-device.

*Note: Under Google Play's Data Safety guidelines, data processed exclusively on the user's device and never transmitted off-device is not classified as "Collected" or "Shared."*
