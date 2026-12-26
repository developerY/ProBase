# Google Play Console Data Safety Form Guide for KoColor

This document provides the exact responses and field mappings required for completing the **Data Safety** section in Google Play Console for **KoColor**.

---

## 1. Executive Summary & Core Declarations

* **Does your app collect or share any of the required user data types?**  
  👉 **Yes** (Photos, Location, User IDs, App Activity, App Info and Performance, Device Identifiers, and user-entered content sent to AI features).
* **Is all of the user data collected by your app encrypted in transit?**  
  👉 **Yes** (All app endpoints use HTTPS; cleartext traffic is not permitted).
* **Do you provide a way for users to request that their data be deleted?**  
  👉 **Yes** (Local data is deleted in-app or upon uninstallation; analytics deletion requests are sent by email).

---

## 2. On-Device vs. Cloud Processing

1. **Portraits (Skin & Color Calibration):** Analyzed on-device and not sent to cloud AI.
2. **Clothing Photos:** `ClothingCaptureViewModel.analyzePhotos()` uploads the captured photos to Gemini through Firebase AI Logic. **Declare Photos as Collected.**
3. **AI Text Requests:** Text sent to cloud AI can include the user's request, wardrobe and cosmetic item details, appearance categories, and skin, eye and hair color values. When the user selects Gemma or other providers fail, this text can go to Google through ZoeWave's Cloudflare Worker (`server/Gemma/kocolor-gemma-proxy`), so treat Cloudflare as a service provider.
4. **Health Connect:** Not used. All Health Connect permissions are removed from the release manifest.

---

## 3. Detailed Data Type Declarations (Field-by-Field Mappings)

### A. Location & Environmental Weather Data
* **Data Type:** Approximate and Precise Location (the manifest requests both; device coordinates are sent to weather services, and coordinates rounded to about 1 km go to the device's geocoding service when the user detects their location for style analysis; cloud AI receives only the city or region name).
* **Collected?** Yes.
* **Shared?** No.
* **Purpose:** **App Functionality** (Provides ambient temperature and UV index for recommendations).
* **Optional or Required?** Optional.
* **Ephemerally Processed?** Confirm against OpenWeather and Open-Meteo retention terms before answering Yes.

---

### B. App Activity
* **Data Type:** App interactions (e.g., screen views, simulator runs, palette locks).
* **Collected?** Yes (via Firebase Analytics).
* **Shared?** No.
* **Purpose:** **Analytics** & **App Functionality**.
* **Optional or Required?** Required (the app has no analytics opt-out).

---

### C. App Info and Performance
* **Data Type 1: Crash Logs**
  * **Collected?** Yes (via Firebase Crashlytics).
  * **Shared?** No.
  * **Purpose:** **App Functionality** & **Analytics** (Identifying ANRs, NPU execution crashes, and stack traces).
  * **Linked to User?** No (Anonymous).
* **Data Type 2: Diagnostics & Performance Data**
  * **Collected?** Yes (App load times, memory consumption).
  * **Shared?** No.
  * **Purpose:** **Analytics**.

---

### D. Device or Other Identifiers
* **Data Type:** Device or other IDs (Firebase App Instance ID and Firebase installation ID). The Advertising ID (`AD_ID`) is not collected.
* **Collected?** Yes (via Firebase Analytics and Remote Config).
* **Shared?** No.
* **Purpose:** **Analytics** & **App Functionality** (Provides AI model settings, install attribution, app usage metrics).
* **Linked to User?** No (Anonymized).

---

### E. Photos and Videos
* **Data Type:** Photos (clothing photos submitted for AI analysis).
* **Collected?** Yes (sent to Google Gemini through Firebase AI Logic).
* **Shared?** No, provided Google acts as a service provider. Confirm this for the Gemini API tier in use.
* **Purpose:** **App Functionality**.
* **Optional or Required?** Optional.

---

### F. Personal Info and User Content
* **Data Types:** User IDs (Firebase anonymous authentication) and Other user-generated content (AI requests, wardrobe and appearance details).
* **Collected?** Yes.
* **Shared?** No, subject to the same service-provider confirmation as Photos.
* **Purpose:** **App Functionality**.

---

## 4. Play Console Form Section Answers

### Section: Data Collection and Security
| Question | Selection |
| :--- | :--- |
| **Does your app collect or share any user data?** | **Yes** |
| **Is all data collected by your app encrypted in transit?** | **Yes** |
| **Do you provide a way for users to request data deletion?** | **Yes** |
| **Is data processing required for app functionality?** | **Yes** |

### Section: Data Types Table Mappings

| Data Category | Specific Data Type | Collected | Shared | Ephemeral | Purpose | Linked to User |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Location** | Approximate and Precise Location | Yes | No | Confirm | App Functionality | No |
| **Photos & Videos** | Photos (Clothing Analysis) | **Yes** | No | Confirm | App Functionality | Confirm |
| **Personal Info** | User IDs (Anonymous Auth) | Yes | No | No | App Functionality | Confirm |
| **App Activity** | Other User-Generated Content (AI Requests) | Yes | No | Confirm | App Functionality | Confirm |
| **Health & Fitness** | None (Health Connect not used) | **No** | No | N/A | N/A | N/A |
| **App Activity** | App Interactions | Yes | No | No | Analytics | No |
| **App Info & Performance** | Crash Logs | Yes | No | No | Analytics & Functionality | No |
| **App Info & Performance** | Performance Diagnostics | Yes | No | No | Analytics | No |
| **Device Identifiers** | App Instance ID | Yes | No | No | Analytics & Functionality | No |

---

## 5. Google Play Console Health Feature Declarations

KoColor does not use Health Connect, and its release manifest contains no Health Connect permissions. Do not declare Health Connect data types. Review the app's manual hydration tracking against the current Play Console health-feature categories.

---

## 6. Summary of Developer Commitments

1. **No Data Sold:** KoColor does not sell user data or Health Connect bio-markers to data brokers or third parties.
2. **No Advertising Tracking:** KoColor does not use third-party advertising SDKs or cross-app tracking identifiers (like GAID) for targeted advertising.
3. **Local-First Storage:** Portrait analysis stays on-device. Clothing photos leave the device only when the user requests AI analysis.
