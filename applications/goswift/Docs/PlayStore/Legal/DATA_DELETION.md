# Data Deletion Policy for GoSwift

**Effective Date:** December 2026  
**Developer:** ZoeWave  
**Contact Email:** privacy@zoewave.com

GoSwift is built on a **local-first** architecture with no user accounts and no central database storing your health or caffeine tracking records. Because your data lives on your device, you can delete it immediately at any time without contacting us. This page explains how to delete local app data, how to manage your Google Health Connect data, and how ephemeral AI data is handled.

---

## 1. How to Delete Your Local Data
All caffeine logs, hydration estimates, and app preferences (like half-life configuration and daily limits) are stored exclusively in app-private storage on your Android device. ZoeWave cannot access or delete this data remotely.

You can delete your local data using any of the following methods:
* **In-App Deletion:** Delete individual caffeine shots or log entries directly within the GoSwift application timeline.
* **Clear App Storage (Android Settings):** Open **Android Settings → Apps → GoSwift → Storage & cache → Clear storage**. This permanently deletes the local SQLite database and all saved preferences.
* **Uninstall the App:** Uninstalling GoSwift from your Android device immediately and permanently removes all local app databases and preferences.

**No Cloud Backup Copies:** GoSwift explicitly excludes its local database and preferences from Android cloud backups and device-to-device transfers (`allowBackup="false"`). Therefore, deleting local storage or uninstalling leaves no cloud backup copy behind.

---

## 2. Managing Google Health Connect Data
If you have granted GoSwift permission to read or write data to **Google Health Connect**, GoSwift acts as a localized bridge.
* **Written Data (Caffeine & Hydration):** GoSwift may write nutritional and hydration logs into Health Connect. 
* **Deletion:** Because Health Connect is a central hub managed by Google and shared across your apps, **uninstalling GoSwift does not automatically delete the data GoSwift previously wrote to Health Connect.** 
* To delete this data, open the **Health Connect app** on your Android device, navigate to **Data and access**, and you can delete specific entries, delete all data written by GoSwift, or revoke GoSwift's access entirely.

---

## 3. Cloud AI Advisory Processing (Ephemeral)
When the optional Cloud AI Advisory feature is enabled, GoSwift transmits a strictly anonymized, mathematical payload (e.g., total daily consumed milligrams and estimated clearance time) to our AI provider.
* **No Biological Data:** A strict Privacy Wall guarantees that no Health Connect data (such as Sleep, Heart Rate, HRV, or Steps) is ever transmitted to the cloud.
* **Ephemeral Processing:** The sanitized numerical payload is processed **ephemerally in memory** solely to return a personalized trend summary and is **not stored** on servers or used for model training.
* Because no copy is retained by our servers or the AI provider, there is no server-side history to delete.

---

## 4. Data Types & Retention Schedule

| Data Type | Storage Location | How to Delete | Retention Period |
| :--- | :--- | :--- | :--- |
| **Caffeine Logs & Settings** | Local device only (Room DB / DataStore) | Delete in-app, Clear Storage, or uninstall | Deleted immediately by user |
| **Exported Health Data** (Nutrition/Hydration) | Google Health Connect | Delete via the Health Connect app | Managed by Google Health Connect |
| **Sanitized Numeric Telemetry** (optional Cloud AI) | Ephemeral transit only (not stored on servers) | No stored copy to delete | Discarded immediately after AI response |

---

## 5. Contact & Related Policies
* **Developer:** ZoeWave
* **Email:** privacy@zoewave.com
* **Privacy Policy:** [Privacy Policy](PRIVACY_POLICY.md)
* **Terms of Service:** [Terms of Service](TERMS_OF_SERVICE.md)
