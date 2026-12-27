# Data Deletion Instructions

**App Name:** GotMind  
**Developer:** ZoeWave  
**Contact:** developer@ZoeWave.com  
**Effective Date:** December 26, 2026

At ZoeWave, we prioritize your privacy through a "Local-First" architecture. We do not maintain user accounts or central servers. Below are the steps and details regarding the deletion of your data.

## 1. How to Delete Your Data

### Local App Data (Progress, Scores, Bookmarks, Vocabulary, Zen & Tea History, Settings)
All gameplay, bookmarked lessons, saved vocabulary words, meditation & tea history, custom soundscapes, favorite exercises, and quiet time preferences are stored locally on your device.
- **Action:** To permanently delete all local data, **uninstall GotMind** or clear the app's storage in your Android system settings (**Settings > Apps > GotMind > Storage > Clear Data**).
- **Result:** This immediately removes all local records from your device. Because we do not host data on any server, it cannot be recovered by ZoeWave. *(Note: GotMind turns off Android cloud backup, so there is no copy in your Google Account to delete. If you moved phones using a direct device-to-device transfer, also delete the App or its data on the other phone.)*

### Analytics and Stability Data (Firebase)
The app uses Google Firebase to monitor stability (Firebase Crashlytics) and aggregated usage trends (Google Analytics for Firebase). This data is not tied to a personal account, but it is associated with an installation identifier.

- **Action:** To request manual deletion of analytics or diagnostic data associated with your device, email **developer@ZoeWave.com** with your **Firebase Device ID**.
- **Finding your ID:** On the GotMind Home screen, open **Settings** and scroll down to **Support** to see your unique Firebase Device ID.
- **Result:** Upon receiving your ID, we will submit a deletion request via Firebase to remove records associated with that identifier.

## 2. Types of Data Deleted or Retained

- **Deleted:** All local game progress, learning bookmarks/vocabulary, session logs, leaderboards, and custom settings (upon uninstall/clear storage), as well as Firebase analytics and diagnostic events linked to your Device ID (upon request).
- **Retained:** We do not retain personal information (such as names, emails, or contacts) because we never collect it. Only aggregated, non-identifiable statistics remain for quality improvement.

## 3. Data Retention Periods

- **Local Data:** Remains on your device until you clear app storage or uninstall the app.
- **Firebase Crashlytics:** Crash traces are automatically deleted after **90 days**.
- **Google Analytics for Firebase:** Event-level diagnostic data is automatically deleted after the standard Firebase retention period (typically **2 to 14 months**), unless manual deletion is requested earlier using the steps above.

## 4. Contact for Deletion Requests
To submit a deletion request or ask questions regarding your data, contact ZoeWave at:

**developer@ZoeWave.com**
