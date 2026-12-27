# Privacy Policy for GotMind

**Effective Date:** December 26, 2026

This Privacy Policy describes how information is handled when you use **GotMind** (including Games, Learn, and Zen/Mental Wellness, collectively the "App"), developed and published by **ZoeWave**. We are committed to a "Local-First" and privacy-centric approach to mobile gaming, lifelong learning, and wellness. All mental wellness features (guided meditations, breathing exercises, mindfulness exercises, soundscapes, quiet time, tea rituals, and personal progress) and educational features (Daily Discovery, Learning Paths, Explore Knowledge, Crosswords, Saved & Vocabulary) are non-medical, local-first experiences.

## 1. Core Principles
- **Free Forever:** The App is provided at no cost.
- **Ad-Free:** There are no advertisements or advertising IDs (`AD_ID`) within the App.
- **No In-App Purchases:** There are no financial transactions or "pay-to-win" mechanics.
- **No Accounts:** We do not require you to create an account or provide an email address to play, learn, or meditate.

## 2. Information Collection and Use
We do not collect, store, or have access to directly identifying personal information (such as your name, email address, physical address, or contacts). The App does not operate dynamic user-account backend servers; educational catalog updates (lessons, daily words, crosswords/puzzles, and artwork images) are fetched via read-only HTTPS requests from a static Cloudflare Content Delivery Network (CDN), with zero user data or identifiers uploaded.

To maintain stability and improve app quality, the App uses third-party Service Providers that automatically collect limited technical and diagnostic data:

- **Cloudflare Static CDN:** Serves read-only, cryptographically signed educational content bundles and WebP illustrations over HTTPS. Standard transient HTTP network metadata (such as IP address and TLS handshake) is processed by Cloudflare solely to deliver static files at the edge.
- **Google Play Services:** Used for app distribution and core platform functionality.
- **Firebase Crashlytics:** Collects crash logs, stack traces, and non-personal diagnostic data (such as device model, OS version, and Crashlytics installation UUIDs) to identify and fix bugs.
- **Google Analytics for Firebase:** Collects aggregated, non-personally-identifying usage metrics (such as screen views, session stability, and feature usage) using Firebase App Instance IDs.

For details on how these providers handle technical data, please review the [Cloudflare Privacy Policy](https://www.cloudflare.com/privacypolicy/), [Google Privacy Policy](https://policies.google.com/privacy), and [Firebase Privacy and Security](https://firebase.google.com/support/privacy).

## 3. Data Storage, Backups, and Internet Usage
The App operates on a **Local-First Storage** model:
- All game progress, completed lessons, learning bookmarks, saved vocabulary, meditation and tea session history, high scores, and preferences are stored 100% locally on your device.
- We never upload or transmit your personal learning progress, bookmarks, scores, or wellness records to ZoeWave or any server.
- Static educational content (lessons, daily words, puzzles, and images) is downloaded read-only over HTTPS from our static Cloudflare CDN, cryptographically verified on-device (SHA-256 and Ed25519 signature verification), and cached locally so GotMind Learn works offline.
- The App turns off Android cloud backup, so your local app data is not backed up to your Google account. If you move to a new phone using a direct device-to-device transfer, some devices may copy local app data to the new phone. That transfer is handled by your device's operating system, not by ZoeWave.
- Internet access is used solely for read-only static educational content downloads from Cloudflare CDN and by the diagnostic SDKs listed in Section 2.

## 4. Data Retention and Deletion
- **Local Data:** Retained on your device until you clear the App's storage or uninstall GotMind. Because we have no access to your device, uninstalling the App or clearing its storage permanently deletes all local progress, cached lessons, scores, bookmarked lessons, saved vocabulary, and settings.
- **Diagnostic & Analytics Data:** Firebase Crashlytics retains crash traces for 90 days, and Google Analytics for Firebase retains event-level data for 2 to 14 months before automatic deletion. To request earlier deletion of Firebase data associated with your device, find your **Firebase Device ID** in the App under **Settings > Support** (open Settings from the Home screen) and email it to **developer@ZoeWave.com**. Full instructions are available in our [Data Deletion Instructions](https://github.com/developerY/ProBase/blob/main/applications/gotmind/Docs/Data_Deletion_Instructions.md).

## 5. Source Availability
The source code for this App is available for review ("Source Available"), though it is not licensed as Open Source. This transparency is intended to allow independent verification of our privacy claims and technical architecture.

## 6. Children’s Privacy
The App is not directed to children under the age of 13, and we do not knowingly collect personally identifiable information from children under 13. If you believe a child has provided personal information through any channel associated with us, please contact us so we can address it promptly.

## 7. Security
Because gameplay, wellness, and personal learning progress are stored locally and never transmitted to ZoeWave servers, the security of your local data relies on the security of your device. Static educational content downloaded from our Cloudflare CDN is served over HTTPS/TLS and verified on-device against a pinned Ed25519 public key before ingestion, and diagnostic data transmitted to Google/Firebase is encrypted in transit using HTTPS/TLS.

## 8. Changes to This Privacy Policy
We may update this Privacy Policy from time to time. Changes will be posted within the App, in our repository, and on our Google Play Store listing with an updated Effective Date.

## 9. Contact Us
If you have any questions or requests regarding this Privacy Policy, please contact ZoeWave at:

**developer@ZoeWave.com**
