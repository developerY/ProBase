# SeaCatz Privacy Policy

## 1. Data Collection & Usage
SeaCatz is designed as a local-first application. We do not require a user account, and we do not maintain a centralized backend database of user activity.

### Location Data
* **Optional Usage**: The application can function using manually entered coordinates or by dropping a pin on the Ocean Map.
* **Foreground Location**: If the user explicitly taps "Use current location", SeaCatz requests `ACCESS_COARSE_LOCATION` (or Fine if granted). This is used strictly on-device to query nearby weather and ocean APIs (e.g., Open-Meteo). 
* Location data is **never** tracked in the background, sold, or sent to analytics servers.

### Caching
Checklists, custom spots, and recent forecast DTOs are cached locally on the device using SQLite/Room. This data is subject to Android's built-in application sandboxing and can be wiped completely by clearing the app's data in system settings.

## 2. Third-Party APIs
To provide accurate ocean and weather intelligence, SeaCatz transmits coordinate data directly from your device to third-party providers (such as Open-Meteo) to retrieve forecast snapshots. Please refer to their respective privacy policies regarding how they handle anonymous API requests.

## 3. Data Extraction & Backup
SeaCatz sets `allowBackup="true"` for convenience, allowing the Android OS to securely back up local checklists and settings to the user's Google Drive. We do not have access to these backups.

## 4. Changes to this Policy
If our data collection practices change, we will update this document and notify users within the app before any new data collection occurs.
