# Privacy Policy for KoColor

**Effective Date:** December 25, 2026

**ZoeWave LLC** ("we", "us", or "our") provides the KoColor application as a Commercial service. This application is intended for use as is.

---

### 1. Information Collection and Use: Local-First Architecture
KoColor keeps your content on your device by default, and sends specific data to the services listed in this policy when a feature needs it.
* **Stored on Your Device:** Your wardrobe inventory, cosmetics, fashion profile, color calibration profile, daily style plans, hydration logs, and captured photos are stored on your device (Room & DataStore). ZoeWave LLC does not operate servers that store this content.
* **Device Backups:** If Android backup is enabled on your device, Android may include KoColor app data in your Google account backup. You can control this in Android Settings.
* **No Sign-Up Required:** You do not need to provide a name, email address, or password. The app signs in to Firebase Authentication anonymously, which creates a random user ID used to authorize cloud AI requests.

---

### 2. Artificial Intelligence & Data Processing
* **Portrait and Facial Analysis (On Device):** Portrait photos used for color calibration are analyzed on your device. They are not sent to cloud AI.
* **Clothing Photo Analysis (Cloud):** When you ask KoColor to analyze clothing photos, **the photos you captured are uploaded to Google's Gemini service through Firebase AI Logic** to identify the garment. Anything visible in those photos, including people or surroundings, is included. If you do not want a photo uploaded, do not use this feature.
* **Styling and Product Requests (Cloud):** Other cloud AI features send text, not photos. Depending on the feature, this can include your request, wardrobe and cosmetic item details, undertone, depth and contrast categories, skin, eye and hair color values, general weather conditions, the city or region you enter or detect for style analysis, and product names, brands, and ingredients.
* **On-Device AI:** On supported devices, some styling requests may run on the device instead of in the cloud.

---

### 3. Device Permissions
* **Camera & Photos:** Used to capture or select portrait, clothing, and product photos. Clothing photos are uploaded only for the analysis described in Section 2.
* **Location (Optional):** Your device location, which may be precise if you grant that permission, is sent to OpenWeather and Open-Meteo to retrieve temperature, UV index, and related conditions. If you use location detection for style analysis, your approximate coordinates (rounded to about 1 km) are sent to your device's geocoding service, usually provided by Google, to find your city or region. Only that place name is included in the AI request. If you deny permission, a default location is used.
* **Microphone (Optional, Connected Glasses Only):** Requested when you open the KoColor experience on connected display glasses. Voice features there use the device's speech recognition service, which may process audio according to that provider's policy.
* **Notifications (Optional):** Used to show app notifications.
* **Health Connect:** KoColor does not request Health Connect permissions or read Health Connect data. Hydration logs are entered by you and stored on your device.

---

### 4. Analytics, Performance & Tracking
* **Google Analytics & Crashlytics:** KoColor uses **Google Analytics for Firebase** and **Firebase Crashlytics** for anonymized usage metrics, performance monitoring, and app stability. Google Analytics utilizes an anonymous App Instance ID to measure install attribution, app usage trends, and crash diagnostics. **KoColor does not request or collect the Advertising ID (`AD_ID`).**
* **No Third-Party Ads:** We do not display third-party advertisements or sell user data to data brokers.

---

### 5. Third-Party Services and API Integration
KoColor utilizes a limited number of industry-standard third-party services to ensure application stability and performance:

#### **A. Stability and Analytics (Standard)**
The app uses SDKs to monitor performance, ANRs, and anonymized usage trends. These services use an anonymous **App Instance ID** to distinguish device software versions:
* [Google Play Services](https://policies.google.com/privacy)
* [Firebase Crashlytics](https://firebase.google.com/support/privacy/) (For crash reporting and stability debugging)
* [Google Analytics for Firebase](https://firebase.google.com/policies/analytics) (For anonymized usage metrics)

#### **B. Weather, Product, and Catalog Services**
These services receive the request details needed to answer a lookup, along with standard connection data such as your IP address:
* **Weather:** OpenWeather and Open-Meteo (location).
* **Product and ingredient information:** Open Beauty Facts, Open Products Facts, openFDA, PubChem, and Makeup API (such as barcodes, brands, product names, or ingredients).
* **Color information:** The Color API (color values).
* **Catalog downloads:** KoColor's content delivery network.

#### **C. Google Firebase and Gemini**
Firebase Authentication, App Check / Play Integrity, and Firebase AI Logic authorize and process cloud AI requests. Firebase Remote Config tells the app which AI models to use; checking for updates sends Google a Firebase installation ID and basic app and device details. If you select Gemma in Settings, or other AI services are unavailable, a text request may instead go through a proxy that ZoeWave LLC runs on Cloudflare, which forwards it to Google. The proxy is not used for photos, and it does not store or log the text of requests. See the [Google Privacy Policy](https://policies.google.com/privacy).

#### **D. Optional Developer Intelligence (BYOK Model)**
Users may optionally provide their own **Google Gemini API Key** in settings for custom AI quota allocation:
* **Local Storage of Keys:** If provided, your API Key is stored on your device and sent to Google to authenticate your Gemini requests. ZoeWave LLC does not receive it.
* **Governing Policies:** Interactions using custom API keys are subject to the [Google API Services User Data Policy](https://developers.google.com/terms/api-services-user-data-policy) and [Google Privacy Policy](https://policies.google.com/privacy).

---

### 6. Children’s Privacy
KoColor is a personal style and wellness utility rated **13+**. We do not knowingly collect personally identifiable information from children. The application has no social feeds, public profile pages, or peer-to-peer messaging.

---

### 7. Data Deletion and User Control
You control the content stored on your device:
* **In-App & Storage Deletion:** Deleting the KoColor application or clearing app storage in Android Settings removes its local databases, color profiles, and stored images from the device. Copies in an Android backup are managed through your Google account.
* **Analytics Deletion Request:** Clearing app storage or uninstalling resets the anonymous App Instance ID. To request deletion of analytics data, copy the ID from **Settings > About** first, then email it to **Developer@ZoeWave.com**.

---

### 8. Changes to This Privacy Policy
We may update our Privacy Policy periodically to reflect technical, operational, or regulatory updates. You are encouraged to review this page for updates.

---

### 9. Contact Us
If you have questions regarding our privacy architecture or this policy, please contact us at: **Developer@ZoeWave.com**.
