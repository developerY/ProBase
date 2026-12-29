# SeaWeed Google Play Store Submission Guide

This document outlines the step-by-step instructions for submitting the SeaWeed Android application (mobile and wear OS) to the Google Play Store, ensuring full compliance with Google Play Developer Policies.

## 1. Prerequisites & Assets
Before logging into the Google Play Console, ensure you have the following assets ready:
*   **Signed AABs:** The release-signed Android App Bundles for both mobile and wear OS (`mobile-release.aab` and `wear-release.aab`).
*   **Version Codes:** Verify that both AABs have unique and incremented `versionCode`s compared to previous uploads (`mobile = 6`, `wear = 50006` for `v1.0.0`).
*   **Privacy Policy URL:** Ensure `https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/PrivacyPolicy.md` is live and accessible (verified `HTTP 200`).
*   **Store Listing Assets:** App icon, feature graphic, screenshots (phone, tablet, and wear OS), short description, and full description.

## 2. Play Console Policy Declarations
Based on the SeaWeed architecture, the following declarations must be completed under **App content** in the Play Console (see screenshot reference).

### Data Safety
SeaWeed is a local-first app, but it does leverage some standard cloud functionality.
*   **Data Collection & Security:**
    *   *Does your app collect or share any of the required user data types?* **Yes**.
    *   **App activity and Diagnostics:** You must declare **Firebase Analytics** (app interactions/diagnostics) and **Firebase Crashlytics** (crash logs).
    *   **Optional AI Data:** Declare optional ephemeral cloud AI receipt text processing (PII-redacted, encrypted in transit via HTTPS, not used to train models).
    *   *Is your app's data encrypted in transit?* **Yes** (Firebase Analytics/Crashlytics and Google APIs use HTTPS).
    *   *Do you provide a way for users to request that their data be deleted?* **Yes** (In-app **Settings -> Delete All Local Data** wipes local databases/files, and link to `https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/DataDeletion.md` for Firebase diagnostic deletion requests).
*   *Note:* Since all financial data and receipt images are stored strictly on-device using Room and Tink, you declare **No** for persistent data collection of financial/personal info.

### Financial Features
Google Play has strict policy requirements and a detailed questionnaire for apps dealing with finances. Answer the declaration exactly as follows to reflect SeaWeed's local-first utility architecture:
*   *Does your app provide any financial features?* **Yes**
*   *Which of the following financial features does your app provide?* 
    *   ☑️ **Budgeting and expense tracking**
    *   ❌ Do **NOT** select *Payments or money transfer*. (The Stripe and Google Pay dependencies were explicitly removed for Alpha).
    *   ❌ Do **NOT** select *Personal loans*, *Banking*, *Cryptocurrency*, *Trading*, or *Investments*.
*   *Is your app a licensed financial institution or regulated entity?* **No**. SeaWeed is a personal software utility, not a bank or lender.
*   *Document Uploads / Licensing:* Because you only selected "Budgeting and expense tracking", you will **not** be prompted to upload financial regulatory licenses or proof of registration. If you are prompted for this, you have accidentally checked a regulated category (like lending or banking).
*   *Contact Information:* Financial apps must have an active contact email. Ensure **Developer@ZoeWave.com** is listed in your store listing's contact details.
*   *Terms and Conditions:* While simple budgeting apps have lower friction than loan apps, ensure your in-app Privacy Policy (and website) remains accessible, as reviewers check this for all financial tool declarations.

### Health Apps
*   *Is your app a health app?* **No**. (The `androidx.health` dependency was stripped).

### Government Apps
*   *Is your app developed by or on behalf of a government?* **No**.

### Advertising ID
*   *Does your app use an advertising ID?* **No**. (The `AD_ID` permission is explicitly removed in the manifest).

### Target Audience and Content
*   **Target Age Groups:** Select **13-15, 16-17, and 18 and over**.
*   *Could your store listing unintentionally appeal to children?* **No**.

### Content Ratings
*   Complete the questionnaire. SeaWeed is a utility app with no violence, profanity, or mature content. Expect a rating of **Everyone** or **PEGI 3**.

### Sign-in Details
*   *Does your app require a login?* **No**. (SeaWeed uses Anonymous Auth and does not require user accounts).
*   *Note:* Ensure the reviewers understand that no test credentials are required to access the core app features.

### Ads
*   *Does your app contain ads?* **No**.

### Privacy Policy
*   Enter the live URL: `https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/PrivacyPolicy.md`

## 3. Creating the Release
1.  Navigate to **Testing > Internal testing** (or Closed/Production).
2.  Click **Create new release**.
3.  **App Bundles:** Upload the signed `mobile-release.aab` and `wear-release.aab`.
4.  **Release Notes:** Add release notes for this specific version.
5.  **Save and Review:** Review any warnings.
6.  **Rollout:** Click **Start rollout to Internal testing**.

## 4. Post-Submission Checks
*   Monitor the **Pre-launch report** in the Play Console for any crash or accessibility warnings generated by Firebase Test Lab devices.
*   Keep the `test_seaweed_e2e.sh` scoreboard passing at `FAIL : 0` before any future updates.
