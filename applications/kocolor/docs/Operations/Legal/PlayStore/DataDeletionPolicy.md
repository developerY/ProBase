# Data Deletion Policy for KoColor

**Developer:** [Developer@ZoeWave.com](mailto:Developer@ZoeWave.com)

At KoColor, we take your privacy and data autonomy seriously. KoColor is designed with a **privacy-first, local-first architecture**: your wardrobe, profiles, and photos are stored on your device, and facial color calibration runs there. Some features send data to cloud services, as described below. We do not maintain a centralized cloud database containing your personal identity, wardrobe images, or biometric profiles.

Below are the pathways and guidelines for managing and deleting your data.

---

## 1. How to Delete Your Personal Content (Local Data)

All of your personal wardrobe inventory, cosmetic vanity items, facial color calibration profiles, daily style plans, hydration logs, and uploaded/captured portrait images are stored on your device using local databases (**Room & DataStore**). We do not have access to this data and cannot delete it remotely for you.

### Steps to Delete Your Local Content

1. **In-App Deletion:** You can delete individual clothing items, cosmetics, or saved style advice entries directly within the KoColor app interface (e.g., in the **Wardrobe**, **Vanity**, or **Collection Detail** screens).

2. **Reset App Data:** Navigate to:

   **Android System Settings → Apps → KoColor → Storage & Cache → Clear Data**

   This will instantly purge all local databases, color profiles, and cached portraits.

3. **Complete Removal:** Uninstalling the KoColor app from your Android device will automatically wipe the local database, image cache, and all associated application data from your device storage.

---

## 2. On-Device AI & Biometric Image Privacy

* **Local NPU Execution:** On-device AI features (**Gemini Nano**) and facial color calibration run on your device. Portrait photos used for calibration are not sent to cloud AI.

* **Cloud AI:** When you request clothing photo analysis, the photos are uploaded to Google's Gemini service through Firebase AI Logic. Other cloud AI features send text, such as your request and wardrobe or product details. Google's terms govern how long it retains this data; deleting the app does not delete data Google has already processed.

* **Backups:** If Android backup is enabled, app data may also be in your Google account backup, which you manage in Android Settings.

---

## 3. How to Request Deletion of Anonymized Analytics Data

While we do not collect personal identifiers (such as names, phone numbers, or email addresses), KoColor uses **Firebase Analytics** and **Crashlytics** to monitor application stability and performance. These services identify app instances using an anonymous **App Instance ID**.

### Steps to Request Deletion of Analytics Data

1. Open KoColor and go to **Settings → About**.
2. Copy your **App Instance ID**. Do this before clearing storage or uninstalling, which resets the ID.
3. Email your deletion request, including the ID, to **[Developer@ZoeWave.com](mailto:Developer@ZoeWave.com)**.
4. To stop further use of the current App Instance ID, clear the app's storage or uninstall it. This resets the ID.

---

## 4. Data Types and Retention Periods

| **Data Type**                               | **Storage Location** | **Deletion Status & Retention Policy**                                                                      |
| ------------------------------------------- | -------------------- | ----------------------------------------------------------------------------------------------------------- |
| **Wardrobe & Cosmetic Inventory**           | On-Device Storage    | **User-Controlled:** Deleted immediately upon in-app deletion, clearing app storage, or app uninstallation. |
| **Facial & Color Calibration Profiles**     | On-Device Storage    | **User-Controlled:** Stored locally in Room DB. Wiped immediately upon app uninstallation.                  |
| **Portrait Photos & Camera Captures**       | On-Device Storage    | **User-Controlled:** Stored locally on internal storage. Deleted immediately upon app uninstallation.       |
| **Hydration Logs**                          | On-Device Storage    | **User-Controlled:** Entered by you. Health Connect is not used.                                            |
| **Clothing Photos Sent for AI Analysis**    | Google Gemini        | **Provider-Controlled:** Retained according to Google's terms.                                              |
| **Crash Logs & Performance Metrics**        | Firebase Crashlytics | **Automated Cleanup:** Scrubbed from Firebase servers within 90 days of the crash event.                    |
| **Analytics Identifiers**                   | Firebase Analytics   | **By Request:** Kept for up to 14 months unless a manual deletion request is submitted. |

---

## 5. Contact for Privacy & Data Inquiries

If you have any questions regarding your data, privacy rights, or this policy, please reach out to us:

* **Developer:** ZoeWave Development Team
* **Email:** [Developer@ZoeWave.com](mailto:Developer@ZoeWave.com)
* **Privacy Policy:** Accessible within the app at **Settings → About → Privacy Policy**
