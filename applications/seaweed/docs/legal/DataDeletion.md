# Data Deletion Policy for SeaWeed

**Effective Date:** December 13, 2026  
**Developer:** ZoeWave / (Siamak Ashrafi)  
**Contact Email:** Developer@ZoeWave.com

SeaWeed is built on a **local-first** architecture with no user accounts and no central database storing your financial records. Because your financial data lives on your device, you can delete it immediately at any time without contacting us. This page explains how to delete local app data and how off-device diagnostic, analytics, and ephemeral AI data are handled.

---

## 1. How to Delete Your Local Financial Data & Receipt Images
All transactions, recurring bills, categories, spending budgets, budget envelopes, Tink-encrypted receipt images, and any optional Bring Your Own Key (BYOK) Gemini API key are stored exclusively in app-private storage on your Android device. ZoeWave LLC cannot access or delete this data remotely.

You can delete your local data using any of the following methods:
* **In-App Deletion:** Delete individual transactions, categories, or budget envelopes directly inside SeaWeed, or use the **Clear Data** option in **Settings** to wipe your local ledger.
* **Clear App Storage (Android Settings):** Open **Android Settings → Apps → SeaWeed → Storage & cache → Clear storage**. This permanently deletes the local Room database, all encrypted receipt images, cryptographic keyset preferences, any locally saved BYOK API key, and resets your local installation identifiers.
* **Uninstall the App:** Uninstalling SeaWeed from your Android device immediately and permanently removes all local app databases, encrypted receipt files, and preferences.

**No Cloud Backup Copies:** SeaWeed explicitly excludes its local database, encrypted receipt images, and keyset preferences from Android cloud backups and device-to-device transfers, so deleting local storage or uninstalling leaves no cloud backup copy behind.

---

## 2. Cloud AI Receipt Processing (Purchase History — Ephemeral)
When optional cloud AI receipt classification is enabled, SeaWeed performs optical character recognition (OCR) locally on your device, strips personal identifiers, and transmits only **PII-redacted receipt text** (never raw receipt images) over HTTPS to **Firebase AI Logic (Google Gemini)** or our **Cloudflare AI Proxy (Gemma)**.
* This redacted text is processed **ephemerally in memory** solely to return structured expense data and is **not stored** on servers.
* Because no copy is retained by servers, there is no server-side receipt or transaction history to delete.
* If you use **Bring Your Own Key (BYOK)**, requests are sent directly from your device to Google AI Studio under your own Google API account and Google's retention policies.

---

## 3. Technical Identifiers, Crash Logs & Analytics Data
SeaWeed does not require login or collect your name, email address, or phone number. It uses installation-scoped technical identifiers (**Firebase Anonymous Authentication**, **Firebase Installation ID / App Instance ID**, and **Google Play Integrity App Check**) alongside **Firebase Crashlytics** and **Google Analytics for Firebase** to keep the app secure and stable.

* **Immediate Self-Service Reset:** Clearing SeaWeed's app storage in Android Settings or uninstalling the app immediately discards your temporary Firebase Anonymous Auth session and resets the installation-scoped App Instance ID, disconnecting future app usage from prior anonymized telemetry.
* **Requesting Deletion via Email:** To request deletion of anonymized Firebase Analytics records or ask about diagnostic data associated with your device, email **Developer@ZoeWave.com** with the subject line **"SeaWeed Data Deletion Request"**. Include any available diagnostic/installation identifier (or approximate dates of use and device model). Because SeaWeed uses anonymous, installation-scoped IDs with no user accounts, we will fulfill verifiable deletion requests through the Firebase / Google Analytics console within **30 days** and confirm completion by email.

---

## 4. Data Types & Retention Schedule

| Data Type | Storage Location | How to Delete | Retention Period |
| :--- | :--- | :--- | :--- |
| **Financial Records** (transactions, bills, categories, budgets, envelopes) | Local device only (Room DB) | Delete in-app, Clear Storage, or uninstall | Deleted immediately by user |
| **Encrypted Receipt Images & Optional BYOK API Key** | Local device only (Tink-encrypted / app-private) | Clear Storage or uninstall | Deleted immediately by user |
| **Redacted Receipt Text** (optional Cloud AI / Purchase History) | Ephemeral transit only (not stored on servers) | No stored copy to delete | Discarded immediately after AI response |
| **Anonymous Auth UID & App Instance / Installation IDs** | Installation-scoped (Firebase / App Check) | Reset via Clear Storage or uninstall; email for Analytics scrub | Temporary per install; Analytics IDs auto-expire up to 14 months |
| **Crash Logs & Diagnostics** (Firebase Crashlytics) | Firebase (Google Cloud) | Automatic expiration | Automatically purged after 90 days |
| **App Interactions** (Google Analytics for Firebase) | Firebase (Google Cloud) | Reset ID via Clear Storage/uninstall, or email deletion request | Auto-purged up to 14 months (or earlier upon verified request) |

---

## 5. Contact & Related Policies
* **Developer:** (Siamak Ashrafi) / ZoeWave
* **Email:** Developer@ZoeWave.com
* **Privacy Policy:** https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/PrivacyPolicy.md
* **Data Deletion Policy:** https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/DataDeletion.md