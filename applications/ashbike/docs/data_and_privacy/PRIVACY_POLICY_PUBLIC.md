# Privacy Policy for AshBike

**Last Updated:** November 2026

Welcome to **AshBike**! This Privacy Policy applies to the Android application developed under package identifier `com.zoewave.probase.ashbike` by **ZoeWave** ("we", "us", or "our").

We built AshBike to be a powerful, privacy-focused companion for your rides. This policy explains how your data is accessed, processed, stored, and managed on your device.

---

## 1. Data Collection, Access & In-App Usage

AshBike accesses specific device permissions solely to deliver core cycling fitness and telemetry features:

### A. Location Data (`ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION`)
* **In-App Usage:** Location access is used during active cycling workouts to calculate live speed, record ride distance, measure elevation changes, and display your route map.
* **Ride Service Processing:** Location data is processed while a ride is active using an Android Foreground Service with a persistent status bar notification, allowing tracking to continue seamlessly when your screen is off.
* **Privacy Guarantee:** Location data is saved exclusively in the app's local database on your device. It is **never sold, shared with third parties, or transmitted to external servers**.

### B. Google Health Connect Data
If you explicitly grant permission, AshBike interacts with Android Health Connect to read and write the following fitness data:
* **Distance (`READ_DISTANCE` / `WRITE_DISTANCE`):** Used by the Ride Tracker and Ride History screens to calculate total mileage per session and sync completed bike rides with Health Connect.
* **Exercise Sessions (`READ_EXERCISE` / `WRITE_EXERCISE`):** Used by the Bike Computer and Ride Summary features to log structured cycling workouts to Health Connect.
* **Total Calories Burned (`READ_TOTAL_CALORIES_BURNED` / `WRITE_TOTAL_CALORIES_BURNED`):** Used by the Ride Summary screen to calculate and save estimated energy expenditure for tracked rides.
* **Heart Rate (`READ_HEART_RATE` / `WRITE_HEART_RATE`):** Used to display real-time cardiac intensity during rides and log heart rate samples for synced workout sessions.

*Note: We do not request or access Steps, Cadence, Sleep, Hydration, or Weight data from Health Connect.*

### C. Bluetooth (BLE) & NFC
Used solely on-device to discover and connect to external Bluetooth cycling sensors (Heart Rate monitors, Power meters, Speed/Cadence sensors, Indoor Smart Trainers, and OpenBikeControl remotes) or smart glasses (XR) telemetry displays. Pairing sensors is entirely optional. AshBike supports NFC (Near Field Communication) strictly for on-device Bluetooth sensor pairing (NFC Forum Connection Handover); we do not transmit any local data to the cloud via NFC. MAC addresses and device preferences are stored securely and locally on your device. Heart Rate syncs to Health Connect only if a user specifically pairs a heart rate monitor and explicitly grants Health Connect permission.

### D. Camera Access (`CAMERA`)
Used on-demand strictly when you open the QR Code Scanner in Settings to scan bike route URLs or configuration codes. Camera video frames are processed transiently in real time on your device using ML Kit and are **never recorded, saved to disk, or transmitted to any external server**.

### E. Notifications (`POST_NOTIFICATIONS`)
Used strictly to display a persistent status bar notification while a ride workout is actively tracking in the foreground, showing your current speed, duration, and ride controls.

---

## 2. Telemetry, Crash Reporting & Analytics

To ensure application stability, diagnose bugs, and improve ride features, AshBike includes third-party SDKs provided by Google Firebase:

* **Firebase Crashlytics:** Collects anonymized crash logs, stack traces, and device diagnostic state when an unexpected crash occurs.
* **Firebase Analytics:** Collects high-level feature interaction metrics and performance insights to help us optimize app responsiveness.
* **Advertising ID Collection Disabled:** We explicitly disable Google Advertising ID (`google_analytics_adid_collection_enabled = false`). We do not track you across other applications, nor do we serve ads.
* **Enabled by Default & User Opt-Out Control:** Both Crashlytics and Analytics are enabled by default on app launch to ensure diagnostic reliability out of the box. You have complete control to independently turn off **Crash Reporting** or **Usage Analytics** at any time in the app **Settings**.

---

## 3. Local-First Storage & Data Control

* **No Cloud Accounts Required:** You are not required to create an account or log in to use AshBike.
* **Local Storage & Backup Exclusion:** Your ride history, routes, and performance statistics are stored in an app-private Room Database on your device. Ride data is explicitly excluded from cloud backup and device transfer rules to safeguard your privacy.
* **In-App Deletion:** You can delete individual rides or clear your entire ride history at any time from the Ride History screen.
* **App Uninstall:** Uninstalling the app permanently removes all local databases and stored ride routes from your device.
* **Health Connect Data Management:** Data synced to Google Health Connect can be viewed, modified, or deleted at any time through system settings (`Settings -> Security & Privacy -> Privacy -> Health Connect`).

---

## 4. Data Retention Policy

ZoeWave does not operate cloud servers for AshBike and **does not store or retain your personal ride, location, sensor, or health data on external servers**. Retention depends on the data category:

* **Ride History, GPS Routes, Rider Profile & Paired BLE/NFC Sensors (On-Device Only):** Stored strictly in private local storage on your device and excluded from cloud backup. Retained only for as long as you keep it—until you delete individual rides, clear your history in-app, clear app storage, or uninstall AshBike.
* **Camera (QR Scanner) & Live Weather Requests (Transient):** Processed only in real time to scan a QR code or fetch current local weather conditions and not stored or retained by ZoeWave.
* **Google Health Connect Data:** Never stored or retained on ZoeWave servers. Records synced to Google Health Connect are retained according to your Android Health Connect settings until you modify or delete them in Android System Settings.
* **Crash Reporting (Firebase Crashlytics):** When enabled, crash logs and diagnostic metadata are processed and retained by Google Firebase for **90 days**, after which they are automatically deleted. You can turn off Crash Reporting at any time in AshBike Settings.
* **Usage Analytics (Google Analytics for Firebase):** When enabled, pseudonymous app usage events (with Advertising ID collection disabled) are retained by Google Firebase according to our configured Firebase project retention period (**2 months**), after which event-level data is automatically deleted. You can turn off Usage Analytics at any time in AshBike Settings.

---

## 5. Developer Contact Information

If you have any questions, feedback, or inquiries regarding this Privacy Policy or data handling practices, please contact us:

* **Application Name:** AshBike
* **Package Identifier:** `com.zoewave.probase.ashbike`
* **Developer Name:** ZoeWave
* **Developer Contact Email:** developer@zoewave.com
