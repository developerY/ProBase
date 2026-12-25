# Data Deletion Policy for GoSwift

**Effective Date:** December 2026  
**Last Updated:** 2026-12-25  
**Developer:** ZoeWave  
**Contact Email:** privacy@zoewave.com

GoSwift is built on a **local-first** architecture with no user accounts and no central database storing your health or caffeine tracking records. Because your data lives on your device, you can delete it immediately at any time without contacting us. This page explains how to delete local app data, how to manage your Google Health Connect data, and how ephemeral AI data is handled.

---

## 1. How to Delete Your Local Data
All caffeine, water, and meal logs, preferences (half-life configuration, daily caffeine limit, sleep threshold, hydration goal, theme, and unit system), and optional Reference Limit Calculator inputs (age, weight, height) are stored exclusively in app-private storage on your Android or Wear OS device. ZoeWave cannot access or delete this data remotely.

You can delete your local data using any of the following methods:
* **In-App One-Tap Wipe (`Delete All Local Logs`):** Open **GoSwift → Settings → Delete All Local Logs** and confirm to immediately and permanently delete every caffeine, water, and meal log stored in GoSwift's local Room database.
* **In-App Per-Entry Deletion:** Delete individual caffeine shots or planned entries directly from the **Schedule** timeline using the delete action on any logged item.
* **Clear App Storage (Android Settings):** Open **Android Settings → Apps → GoSwift → Storage & cache → Clear storage**. This permanently deletes both the local SQLite database (`goswift-database`) and all saved Jetpack DataStore preferences (`goswift_preferences.preferences_pb`), including optional calculator profile values.
* **Watch Logs:** Caffeine, water, and meals are synced between your phone and paired watch. Logs you delete on the phone are deleted from the watch the next time the two devices sync. A watch log that has not reached the phone yet is kept. To remove everything from the watch right away, clear the watch app's storage or uninstall it.
* **Uninstall the App:** Uninstalling GoSwift from your Android phone or Wear OS watch immediately and permanently removes all local app databases and preferences on that device.

**No Cloud Backup Copies:** GoSwift explicitly excludes its local SQLite database and Jetpack DataStore preferences directory (`datastore/`) from Android Auto Backup and device-to-device transfers (`android:allowBackup="false"` on both Mobile and Wear OS). Deleting local storage or uninstalling leaves no cloud backup copy behind.

---

## 2. Managing Google Health Connect Data
If you have granted GoSwift permission to read or write data to **Google Health Connect**, GoSwift acts solely as an on-device client.
* **In-App Permission Revocation:** You can immediately revoke GoSwift's Health Connect permissions from **GoSwift → Health Sync → Revoke GoSwift Health Connect Permissions** (or manage them in **Settings → Health Connect Permissions**).
* **Written Data (Caffeine, Nutrition & Hydration):** When permissions are granted, GoSwift writes logged caffeine/macro nutrition entries (`NutritionRecord`) and water entries (`HydrationRecord`) into Health Connect.
* **Deleting Previously Written Health Connect Records:** Because Health Connect is a system-managed central hub shared across your authorized wellness apps, **wiping local logs in GoSwift or uninstalling GoSwift does not automatically delete records previously written to Health Connect.**
* To delete those records, open **Android Settings → Security & privacy → Privacy controls → Health Connect → App permissions / Data and access → GoSwift**, where you can delete individual entries, delete all data written by GoSwift, or revoke access entirely.

---

## 3. Advisory Trend Processing (On-Device & Ephemeral Privacy Wall)
* **Open Testing (`v0.1.0-alpha01`):** GoSwift's 7-day trend summary runs **100% on-device** using a deterministic rule engine (`DeterministicAdvisoryFallback`). Zero network requests are made.
* **Optional Future Cloud AI Advisory:** If an optional Cloud AI provider is enabled in a future release, GoSwift transmits only an anonymized mathematical payload (`SanitizedCaffeineContext`, such as daily consumed milligrams and estimated clearance timing) over HTTPS.
* **No Biological or Profile Data:** A compile-time Privacy Wall guarantees that neither Health Connect data (Sleep, Heart Rate, HRV, Steps, Nutrition, Hydration) nor calculator profile attributes (age, weight, height) are ever transmitted off-device.
* **Ephemeral Processing:** Any opt-in numerical payload is processed ephemerally in memory solely to return a wellness pacing summary and is never stored on servers or used for model training.

---

## 4. Data Types & Retention Schedule

| Data Type | Storage Location | How to Delete | Retention Period |
| :--- | :--- | :--- | :--- |
| **Caffeine, Water & Meal Logs** | Local device only (Room SQLite DB) | `Settings → Delete All Local Logs`, per-item delete (caffeine), Clear Storage, or uninstall | Until deleted by user |
| **Preferences & Optional Calculator Profile** (limits, half-life, theme, units, age/weight/height) | Local device only (Jetpack DataStore, backup-excluded) | Reset in `Settings`, Clear Storage, or uninstall | Until modified or cleared by user |
| **User-Exported JSON File** (optional manual share) | User-chosen share destination (`ACTION_SEND`) | Delete from chosen destination app/file manager | Controlled solely by user |
| **Exported Health Data** (`NutritionRecord` / `HydrationRecord`) | Google Health Connect (on-device system store) | Delete via the Android Health Connect settings UI | Managed by user in Health Connect |
| **Sanitized Numeric Telemetry** (future opt-in Cloud AI) | Ephemeral transit only (disabled / local-only in `v0.1.0-alpha01`) | No stored server copy exists | Discarded immediately upon response |

---

## 5. Contact & Related Policies
* **Developer:** ZoeWave
* **Email:** privacy@zoewave.com
* **Privacy Policy:** [Privacy Policy](PRIVACY_POLICY.md)
* **Terms of Service:** [Terms of Service](TERMS_OF_SERVICE.md)
* **Medical Disclaimer:** [Medical Disclaimer](MEDICAL_DISCLAIMER.md)
