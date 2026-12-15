# Data Deletion Policy for SeaCatz

**Effective Date:** December 2026  
**Developer:** ZoeWave  
**Contact Email:** privacy@zoewave.com

SeaCatz is built on a **local-first** architecture with no user accounts, no required logins, and no central database storing your custom spots, saved checklists, or location data. Because your data lives exclusively on your device, you can delete it immediately at any time without contacting us. This page explains how to delete local app data and how ephemeral location data is handled.

---

## 1. How to Delete Your Local Data
All custom spots, offline-ready local hazard configurations, sport-specific preparation checklists, and user preferences are stored exclusively in app-private storage on your Android device (using an encrypted Room/SQLite database). ZoeWave cannot access, view, or delete this data remotely.

You can delete your local data using any of the following methods:
* **In-App Deletion:** Delete custom pins, checklist items, and saved locations directly within the SeaCatz application. You can also clear cached weather and ocean intelligence data from the app's Settings menu.
* **Clear App Storage (Android Settings):** Open **Android Settings → Apps → SeaCatz → Storage & cache → Clear storage**. This permanently deletes the local SQLite database, settings, and all saved custom spots.
* **Uninstall the App:** Uninstalling SeaCatz from your Android device immediately and permanently removes all local app databases and preferences.

**Cloud Backup Configuration:** SeaCatz supports standard Android OS backups (`allowBackup="true"`) to allow you to restore your checklists on a new device. You can delete these backups at any time by managing your device backup settings via your Google Drive / Android Backup configuration. ZoeWave has no access to these backups.

---

## 2. Third-Party API Processing (Ephemeral)
To provide real-time ocean and weather intelligence, SeaCatz transmits geographic coordinate data (latitude and longitude) from your device to third-party forecasting providers (e.g., Open-Meteo). 
* **Ephemeral Processing:** This coordinate data is processed **ephemerally** solely to return the relevant marine and weather forecast snapshots. 
* **No Server Storage:** We do not route this data through our own servers, nor do we store any history of your queried locations or activities. Because no copy is retained by our servers, there is no server-side location history to delete.

---

## 3. Data Types & Retention Schedule

| Data Type | Storage Location | How to Delete | Retention Period |
| :--- | :--- | :--- | :--- |
| **Custom Spots & Checklists** | Local device only (Room DB) | Delete in-app, Clear Storage, or uninstall | Deleted immediately by user |
| **App Settings & Preferences** | Local device only (DataStore) | Clear Storage or uninstall | Deleted immediately by user |
| **Location Coordinates** (for API queries) | Ephemeral transit only (not stored on our servers) | No stored copy to delete | Discarded immediately after API response |

---

## 4. Contact & Related Policies
* **Developer:** ZoeWave
* **Email:** privacy@zoewave.com
* **Privacy Policy:** [Privacy Policy](PRIVACY_POLICY.md)
