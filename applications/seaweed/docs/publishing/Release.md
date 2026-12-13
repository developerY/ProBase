# Seaweed Release Management

This document tracks the release protocol for the SeaWeed project across its mobile and wear artifacts.

## 1. Versioning Scheme
SeaWeed uses a split `versionCode` scheme for the Google Play Store to allow simultaneous distribution of Mobile and Wear OS artifacts without conflicts.
*   **Mobile App:** Standard monotonic integers (e.g., `versionCode = 5`)
*   **Wear OS App:** Wear form-factor shifted version codes (e.g., `versionCode = 50005` or `6`). Play Store requires the wear app to have a unique `versionCode` within the same track.

*Current Alpha Release:* `0.1.0-alpha01`

## 2. App Bundle (AAB) Generation & Signing
SeaWeed relies on Android Studio's standard release flow for building and signing the production bundles.

*   **Signing:** Android Studio signs **both** the Mobile and Wear AABs using the SeaWeed release Keystore (`SeaWeed.jks`). No custom Gradle `signingConfigs` blocks are required in the Wear module, as the Studio flow handles standard injection for both modules during the "Generate Signed Bundle" workflow.
*   **Artifacts:** 
    *   `mobile-release.aab`
    *   `wear-release.aab`

## 3. Upload & Rollout Steps
1. In Android Studio, navigate to **Build > Generate Signed Bundle / APK**.
2. Select **Android App Bundle** and click Next.
3. Choose the `seaweed/apps/mobile` module, input your Keystore credentials, and finish to generate the Mobile AAB.
4. Repeat the process for the `seaweed/apps/wear` module to generate the Wear AAB.
5. Follow the `GooglePlaySubmissionGuide.md` declarations.
6. Upload both generated `.aab` artifacts to a single release track (e.g., Internal Testing).
