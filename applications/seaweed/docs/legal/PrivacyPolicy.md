# Privacy Policy for SeaWeed

**Effective Date:** December 13, 2026

**ZoeWave** ("we", "us", or "our") provides the **SeaWeed** financial application as a commercial service. This Privacy Policy explains how SeaWeed handles your information, what limited data is processed off-device, and how you control your data.

---

### 1. Local-First Architecture & Data Storage
SeaWeed is designed around a **local-first** architecture:
* **On-Device Financial Records:** Your transactions, recurring bills, categories, spending budgets, and budget envelopes are stored locally on your device inside an app-private database protected by Android's operating-system file-based encryption.
* **Encrypted Local Receipt Images:** Captured receipt images remain on your device in app-private storage and are encrypted at rest using Google Tink streaming encryption backed by the Android Keystore.
* **Excluded from Cloud Backups:** SeaWeed explicitly excludes its local database, encrypted receipt images, and cryptographic keyset preferences from Android cloud backups and device-to-device transfers.
* **No User Accounts Required:** You are not required to create an account, sign in, or provide your name, email address, or phone number to use SeaWeed.

---

### 2. Receipt Processing & Generative AI
SeaWeed combines on-device optical character recognition (OCR) and deterministic local math with optional cloud AI classification to automate expense entry.
* **On-Device OCR & PII Redaction First:** Receipt images are processed locally on your device to extract text. Before any receipt text leaves your device for optional cloud AI classification, SeaWeed automatically strips personal identifiers (such as emails, phone numbers, and street addresses) and masks multi-digit account numbers. **Raw receipt images are not uploaded to cloud AI servers.**
* **Hosted Cloud AI (Optional, Ephemeral):** When cloud AI receipt classification is enabled, redacted receipt text (such as merchant names, dates, line items, and totals) is transmitted over HTTPS to **Firebase AI Logic (Google Gemini)** or our **Cloudflare AI Proxy (Gemma)**, authenticated via Firebase Anonymous Authentication and Google Play Integrity App Check. This text is processed ephemerally in memory solely to return structured expense data; it is not stored on ZoeWave servers and is not used by ZoeWave to train AI models.
* **Bring Your Own Key (BYOK) (Optional):** You may optionally configure your own Google Gemini API key from Google AI Studio. Your API key is stored locally on your device and transmitted directly to Google via secure HTTP headers (`x-goog-api-key`) without passing through ZoeWave servers. Interactions using your own key are governed by Google's [API Services User Data Policy](https://developers.google.com/terms/api-services-user-data-policy) and [Google Privacy Policy](https://policies.google.com/privacy).
* **Offline & Local-Only Use:** Core expense tracking, budgets, envelopes, and deterministic receipt totals continue to work locally without cloud AI.

---

### 3. Information Collected & Google Play Data Safety Alignment
ZoeWave **does not sell your data** and **does not share user data with third parties** for advertising or data brokering. The following limited data types may be collected by SeaWeed and its infrastructure service providers strictly to operate, secure, and improve the app:
* **Financial Info (Purchase History — Optional, Ephemeral):** Redacted receipt text (merchant, line items, and totals) transmitted ephemerally only when you use cloud AI receipt classification. Stored financial ledgers, budgets, and envelopes remain on your device.
* **App Activity (App Interactions):** Anonymized interaction events (such as screen views and feature usage) collected via Google Analytics for Firebase to improve app usability.
* **App Info and Performance (Crash Logs, Diagnostics, Performance Data):** Crash stack traces and performance metrics collected via Firebase Crashlytics to diagnose bugs and maintain stability.
* **Device or Other IDs:** Installation-scoped technical identifiers (Firebase Installation ID, Play Integrity App Check attestation tokens, and temporary Firebase Anonymous Authentication IDs) used strictly for app functionality, analytics, and fraud/abuse prevention. These IDs are not linked to your real-world identity.

---

### 4. Device Permissions
SeaWeed requests only the permissions required for its features:
* **Camera (`CAMERA`):** Used solely to scan paper receipts for local OCR and expense entry. Camera hardware is optional; manual entry works without it.
* **Internet & Network State (`INTERNET`, `ACCESS_NETWORK_STATE`):** Used for optional cloud AI receipt classification, Play Integrity App Check verification, and Firebase diagnostics/analytics.
* **Notifications (`POST_NOTIFICATIONS`):** Used only if you enable local app reminders or system notifications.

SeaWeed does **not** request access to your location, contacts, SMS, microphone, or shared external storage.

---

### 5. Advertising & Tracking
* **No Advertising ID:** SeaWeed does not collect or use the Google Advertising ID (`AD_ID`) or Android AdServices APIs. These permissions are explicitly removed from our release builds.
* **No Third-Party Ads:** SeaWeed contains no third-party advertising SDKs.

---

### 6. Third-Party Service Providers
SeaWeed relies on the following infrastructure service providers acting on our behalf:
* [Google Play Services & Play Integrity](https://policies.google.com/privacy) (App integrity attestation and abuse prevention)
* [Firebase Authentication (Anonymous)](https://firebase.google.com/support/privacy/) (Installation-scoped session authentication for cloud AI)
* [Firebase Crashlytics](https://firebase.google.com/support/privacy/) (Crash reporting and stability diagnostics)
* [Google Analytics for Firebase](https://firebase.google.com/policies/analytics) (Anonymized usage metrics)
* [Firebase AI Logic (Gemini)](https://firebase.google.com/terms/ai-logic) & [Cloudflare Workers](https://www.cloudflare.com/privacypolicy/) (Ephemeral transit and inference for redacted cloud AI receipt text)

---

### 7. Security & Data Deletion
* **Encryption in Transit:** All network communication uses encrypted HTTPS/TLS connections; unencrypted cleartext network traffic is disabled.
* **Device Security:** Because your financial records live on your device, we recommend enabling Android screen lock, biometrics, or a strong passcode.
* **Deleting Your Data:** You can permanently delete all locally stored financial records, budgets, envelopes, encrypted receipt images, and reset your installation-scoped anonymous ID at any time by clearing SeaWeed's app storage in Android Settings or uninstalling the app. For full deletion instructions or inquiries regarding diagnostic data, see our [Data Deletion Guide](https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/DataDeletion.md).

---

### 8. Children’s Privacy
SeaWeed is a personal financial utility rated **13+**. We do not knowingly collect personally identifiable information from children under 13 (or the applicable age of digital consent in your jurisdiction). If you believe a child has provided personal information, please contact us so we can address it promptly.

---

### 9. Changes to This Privacy Policy
We may update this Privacy Policy as SeaWeed evolves (for example, when adding optional features or additional local encryption layers). Any changes will be posted on this page with an updated Effective Date.

---

### 10. Contact Us & Online Policy
* **Email:** Developer@ZoeWave.com
* **Online Privacy Policy:** https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/PrivacyPolicy.md
* **Data Deletion Instructions:** https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/DataDeletion.md