# Privacy Policy for GoSwift

**Effective Date:** December 2026  
**Last Updated:** 2026-12-25

## 1. Introduction
Welcome to GoSwift ("we", "our", or "us"). GoSwift is a privacy-first caffeine and energy tracking application. We are committed to protecting your personal information and your right to privacy. Because GoSwift is built on a "Local-First" architecture, **we do not collect, transmit, store, or sell your personal data or health data on any external servers.** 

## 2. Information We Process Locally
All data you input or that GoSwift accesses stays on your own devices: your phone and, if you use the watch app, your paired watch.
* **Caffeine Logs:** Time and amount of caffeine ingested are stored in your device's local database.
* **Water and Meal Logs:** The amount of water, and the name and calories of meals you log, with the time of each entry, are stored in your device's local database.
* **Optional Body Profile:** If you choose to use the Reference Limit Calculator, the age, weight, and height you enter are stored locally and used only on your device to suggest a daily caffeine limit and water goal. Entering them is optional, and they are never sent off your device or written to Health Connect.
* **App Preferences:** Settings such as daily limits, half-life, sleep threshold, hydration goal, theme, and units are stored locally.

**Watch and phone:** Caffeine, water, and meals you log on your watch are sent to GoSwift on your paired phone. The phone sends its recent logs (caffeine from the last 7 days, water and meals from the last 2 days) and your caffeine limit, half-life, sleep threshold, water goal, units, and vibration setting to your watch. Your body profile and other Health Connect data are not sent. Both use Google's Wear OS Data Layer. This normally uses Bluetooth. When Bluetooth is not available, Google may relay the data through its servers; it is end-to-end encrypted. We never receive this data.

**Deleting your data:** **Settings → Delete All Local Logs** permanently deletes your caffeine, water, and meal logs from GoSwift on your phone. The copies on your paired watch are deleted the next time the two devices sync. To remove everything from the watch right away, clear the watch app's storage or uninstall it. You can clear your body profile fields in Settings. Clearing the app's storage or uninstalling GoSwift removes everything stored by the app on that device.

**Exporting your data:** If you use **Export Caffeine Logs**, the file goes only to the app or destination you choose in the Android share menu.

## 3. Google Health Connect Data
If you explicitly grant GoSwift permission to interact with Google Health Connect, we may read or write certain health metrics (Sleep, Heart Rate, HRV, Steps, Nutrition, and Hydration). 
* **Write Permissions:** GoSwift may copy your caffeine, water, and meal logs to Health Connect. Deleting logs in GoSwift does not delete copies already written there; you can delete those in Android's Health Connect settings.
* **Read Permissions:** GoSwift may read physiological data solely to present localized insights (e.g., correlating caffeine intake with sleep duration).
* **Strict Isolation:** Your Health Connect data is **never** transmitted to the cloud, **never** used for advertising, and **never** used to train any AI models. You may revoke these permissions at any time via the Health Connect app or device settings.

## 4. AI Advisory Feature
GoSwift includes an optional advisory feature designed to summarize your caffeine habits. **In the current version, this summary is calculated entirely on your device and nothing is sent to an AI service.**
* **Data Sanitization:** If a future version offers a Cloud AI feature and you opt in, the application will use a strict "Privacy Wall." Only aggregated, non-identifiable numerical summaries (e.g., total milligrams consumed) will be sent to the AI service.
* **No Health Data:** Absolutely no Health Connect data (such as heart rate or sleep records) and no body profile data (age, weight, or height) will be transmitted to the AI provider.

## 5. Third-Party Access and Backups
* We do not integrate third-party trackers or advertising SDKs.
* GoSwift explicitly opts out of Android's cloud backup service (`allowBackup="false"`) to ensure your sensitive health telemetry is not inadvertently uploaded to your Google Drive or other cloud storage providers.

## 6. Changes to this Privacy Policy
We may update this Privacy Policy from time to time. The updated version will be indicated by an updated "Effective Date" and will be effective as soon as it is accessible. 

## 7. Contact Us
If you have questions or comments about this policy, please email us at: **developer@zoewave.com**.
