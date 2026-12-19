# GotMind Release Documentation

## Release v0.0.8 (versionCode 8)
- **Feature Additions:** Integrated Mental Wellness / Meditation (Zen) module into GotMind. Includes Guided Meditation, Breathing Exercises, Mindfulness Grounding, Soundscape Audio Engine, Quiet Time Timer, and Personal Zen Progress tracking.
- **Architecture:** Local-first storage using Room 3 database and DataStore preferences. Audio playback powered by procedural `ZenAudioEngine` with zero extra permissions (`minSdk=34`, `targetSdk=37`).
- **Signing:** Manually signed using Android Studio with `GotMind.jks` (alias `gotmind`).

---

Based on the Google Play Console screenshot in `image_26d940.png`, you are running into two closely related errors preventing you from rolling out to Open Testing.

Here is exactly what is happening and how to fix it:

### The Diagnosis

The errors indicate that **your release draft is currently empty**.

1. **"This release does not add or remove any app bundles"**: You haven't attached a new Android App Bundle (.aab) to this specific release, or it was accidentally removed before you hit the "Preview and confirm" stage.
2. **"You can't rollout this release because it doesn't allow any existing users to upgrade..."**: Because there is no new app bundle attached (or if there is, the `versionCode` is the same or lower than an existing release in a lower track like Internal Testing), the Play Store sees no valid upgrade path for your users.

### How to Fix It

To resolve this and successfully launch your open testing track, follow these steps:

1. **Navigate Back:** At the top of the screen (under "Create open testing release"), click on the **1 - Create release** step to go back to the upload page, or click **Discard draft release** on the right to start completely fresh.
2. **Increment Your Version Code:** Before uploading, ensure your new build has a higher `versionCode` than any previous upload (Internal, Closed, or Production). Since you are working with AGP 9.0, double-check that your `versionCode` and `versionName` are correctly incremented in your app-level `build.gradle.kts` file.
3. **Upload the Bundle:** In the "App bundles" section of the "Create release" page, upload your generated `.aab` file.
4. **Save and Preview:** Once the upload finishes processing and appears in the list of added bundles, click **Save** and then **Review release** (or Next) to return to the preview screen.

Once the new bundle with a higher version code is successfully attached, those errors will clear out, and the gray "Save" button in the bottom right will change to a blue "Start rollout to Open testing" button.

## Manual Release Signing & Repository Hygiene

### Repository Hygiene
- **`.gitignore`**: The root `.gitignore` correctly ignores `*/build/` artifacts and `google-services.json` files, preventing secrets from leaking.
- **Firebase Scope**: The `google-services.json` located at `applications/gotmind/apps/mobile/google-services.json` properly scopes to `com.zoewave.probase.gotmind` and contains exactly 5 client entries under the shared `android-zoewave` project.

### Android Studio Manual Signing Workflow
Since we do not commit keystore credentials or configure `signingConfig` in `build.gradle.kts` for security reasons, you must manually sign the release bundle in Android Studio before uploading to Google Play.

1. **Build the Release Bundle**:
   - Go to **Build** > **Generate Signed Bundle / APK...**
   - Select **Android App Bundle** and click Next.
2. **Keystore Configuration**:
   - **Key store path**: Browse to your secure, offline storage location for `GotMind.jks`.
   - **Key alias**: `gotmind`
   - Enter your keystore password and key password.
   - Click **Next**, select the `release` build variant, and click **Finish**.
3. **Pre-Upload Verification**:
   - The generated `.aab` file will be located at `applications/gotmind/apps/mobile/release/mobile-release.aab`.
   - Verify the signature manually using `jarsigner`:
     ```sh
     jarsigner -verify -verbose -certs applications/gotmind/apps/mobile/release/mobile-release.aab
     ```
   - Ensure the output states `jar verified`.
4. **Upload to Play Console**: Upload the `.aab` to the current track on the Google Play Console as detailed above.
