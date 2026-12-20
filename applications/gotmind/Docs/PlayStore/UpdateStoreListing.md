Follow these five phases in order to build your signed GotMind release candidate (covering **Games**, **Learn**, and **Zen / Zen Tea**), align all Google Play Console disclosures, and roll out cleanly to **Open Testing** and **Production**.

---

## Phase 1: Local Pre-Flight, Signing & Verification

1. **Bump `versionCode` and `versionName`:** Open `applications/gotmind/apps/mobile/build.gradle.kts` and verify `versionCode` is strictly higher than every bundle previously uploaded to any track (Internal, Closed, Open, or Production)—for example, bump `7` to `8` and `versionName` to `"0.0.8"` if `7` was already uploaded. Update `applications/gotmind/Docs/PlayStore/Release/Release.md` to match.
* *Verify:* `versionCode` in `build.gradle.kts` matches the newest entry in `Release.md`.


2. **Commit & Push Legal Docs to `main`:** Commit all GotMind changes and push your updated `Privacy_Policy.md` and `Data_Deletion_Instructions.md` to the `main` branch on GitHub so Google Play reviewers see the updated Games, Learn, and Zen/Tea disclosures.
* *Verify:* Open both GitHub URLs in an incognito browser tab and confirm they load publicly without a sign-in prompt and show your latest Effective Date.


3. **Run the Full E2E Suite (No `--fast`):**
```bash
./scripts/test_gotmind_e2e.sh

```


* *Verify:* Output ends with `FAIL : 0`, `Dirty Tree : 0`, `targetSdk=37`, `proguard_map=True`, `baseline.prof=True`, 16 KB ELF alignment passed, zero leaked permissions, and `Live hosted policy on GitHub matches local ... byte-for-byte!`.


4. **Fresh-Install & Live Device Smoke Test:** Uninstall any older GotMind dev build from your physical phone or 16 KB emulator (required so the updated `version = 1` Room schema initializes cleanly without a migration crash), then run:
```bash
./scripts/test_gotmind_e2e.sh --device

```


* *Verify:* `connectedDebugAndroidTest` and the cold-launch smoke test both pass. Manually click through the 3-pillar **Front Page**, **Games** (MemBlox, SoundMind, Leaderboard), **Learn** (Discover, Paths, Explore, Saved, My Learning, Lesson Detail + reading audio), **Zen** (all 7 Meditation screens + all 4 Zen Tea screens + Personal Zen Progress logging across app restart), audio mutual exclusion between Zen/Tea/Learn, Light/Dark theme switching, and **Settings > About** (dynamic version, Privacy Policy link, Firebase Device ID).


5. **Generate the Signed Release AAB in Android Studio:** Go to **Build > Generate Signed App Bundle / APK > Android App Bundle**, select the `mobile` app module, choose `GotMind.jks` with your upload key alias/passwords, pick the `release` build variant, and click **Create**.
* *Verify:* Android Studio reports `Generate Signed Bundle: App bundle(s) generated successfully` and outputs `mobile-release.aab`.


6. **Verify the Signed Bundle Signature:**
```bash
./scripts/test_gotmind_e2e.sh --fast --signed-aab /path/to/mobile-release.aab

```


* *Verify:* Output prints `[PASS] Signed AAB signature verified via jarsigner`.



---

## Phase 2: Play Console App Content & Policy Declarations

Sign in to [Google Play Console](https://play.google.com/console), select **GotMind**, and navigate to **Monitor and improve > Policy and programs > App content**. Complete or update each section below before uploading the new bundle:

1. **Health apps (Required for Zen, Tea & Brain Games):**
* Click **Start** (or **Manage**) under **Health apps**.
* Select **Stress Management, Relaxation, Mental Acuity** (covers mindfulness, meditation, relaxation techniques, and cognitive health / brain training games).
* Leave all clinical, diagnostic, medical-device, and Health Connect categories unchecked, then click **Next** and **Save**.
* *Verify:* Status updates to **Completed** with only the wellness/mental-acuity category selected.


2. **Privacy policy:**
* Click **Manage** under **Privacy policy** and confirm the URL is:
  `[https://github.com/developerY/ProBase/blob/main/applications/gotmind/Docs/Privacy_Policy.md](https://github.com/developerY/ProBase/blob/main/applications/gotmind/Docs/Privacy_Policy.md)`
* *Verify:* The URL matches the link wired in **Settings > About** inside the app.


3. **Data safety:**
* Click **Manage** under **Data safety** and fill out the form to match your bundled Firebase Crashlytics and Google Analytics for Firebase SDKs:
* **Does your app collect or share any of the required user data types?** -> **Yes**
* **Is all of the user data collected by your app encrypted in transit?** -> **Yes** (Firebase encrypts traffic via HTTPS/TLS)
* **Do you provide a way for users to request that their data is deleted? (No account creation):** Select **No** for account creation, select **Yes** for non-account data deletion requests, and enter:
  `[https://github.com/developerY/ProBase/blob/main/applications/gotmind/Docs/Data_Deletion_Instructions.md](https://github.com/developerY/ProBase/blob/main/applications/gotmind/Docs/Data_Deletion_Instructions.md)`
* **Data types to select (mark each as *Collected*, *Not shared*, and *Collection required*):**
* **App activity > App interactions** — Purpose: *Analytics* (Google Analytics for Firebase events and Crashlytics breadcrumb logs)
* **App info and performance > Crash logs** — Purpose: *App functionality, Analytics* (Firebase Crashlytics stack traces)
* **App info and performance > Diagnostics** — Purpose: *App functionality, Analytics* (Crashlytics device/app state and Firebase sessions metrics)
* **Device or other IDs** — Purpose: *App functionality, Analytics* (Firebase App Instance ID and Crashlytics Installation UUID)




* Click **Next** and **Save**.
* *Verify:* The Data safety preview card displays *No data shared with third parties*, *Data is encrypted in transit*, and *You can request that data be deleted*.


4. **Advertising ID:**
* Click **Manage** under **Advertising ID** and confirm **No** (GotMind is ad-free and strips `com.google.android.gms.permission.AD_ID` from the merged manifest).
* *Verify:* Saved as **No**.


5. **Target audience and content / Content rating:**
* Confirm your target age group is **13+** (not directed to children under 13) so it aligns with Section 6 of `Privacy_Policy.md` and avoids triggering a Families Policy review.
* *Verify:* **App content > Actioned** shows zero overdue policy items.



---

## Phase 3: Refresh Main Store Listing & Visual Assets

Navigate to **Grow > Store presence > Main store listing** and update the public store page to showcase all three pillars:

1. **App Name (max 30 characters):** Confirm the listing title matches the app name referenced in `Privacy_Policy.md` and `Data_Deletion_Instructions.md` (for example, `GotMind` or `GotMind Games`—keep all three consistent).
2. **Short Description (max 80 characters):** Summarize all three pillars cleanly, e.g.:
   `Brain games, daily learning, and Zen meditation & tea rituals. Free & ad-free.`
3. **Full Description (max 4,000 characters):** Paste your updated copy from `applications/gotmind/Docs/PlayStore.md` covering:
* **Games:** MemBlox, SoundMind / MindWave, local Hall of Fame Leaderboard
* **Learn:** Daily Discovery, Learning Paths, Explore Knowledge, Saved & Vocabulary, My Learning
* **Zen:** Guided Meditation, Breathing Exercises, Mindfulness, Layered Soundscapes, Quiet Time, Zen Tea (Ceremonies, Seasonal Rituals, Step-by-Step Sessions, Utensils Guide), and Personal Zen Progress
* **Privacy & Disclaimer:** Highlight *Free, Ad-Free, No Accounts, Local-First* and include a clear non-medical note (e.g., *"GotMind is designed for general mental fitness, learning, and relaxation and is not a medical device or clinical treatment."*).


4. **Screenshots & Graphics:**
* Replace older placeholder screenshots with fresh captures showing the **3-pillar Front Page**, **MemBlox**, **SoundMind**, **Learn** (Discover + Lesson Detail), **Zen Meditation**, and **Zen Tea** (upload 2–8 phone screenshots; optionally add 7-inch and 10-inch tablet screenshots to highlight your adaptive layout).
* Confirm the 512 × 512 app icon, 1024 × 500 feature graphic, app category, tags, and `developer@ZoeWave.com` support email under **Store settings**.


5. Click **Save**.
* *Verify:* No red character-count or image-dimension errors remain on the Main store listing page.



---

## Phase 4: Upload & Roll Out to Open Testing

1. **Open the Track:** Go to **Test and release > Testing > Open testing**.
2. **Clear Any Stale Draft:** If an older empty draft release is still open, click **Discard draft release** in the top right so you start clean.
3. **Create the Release:** Click **Create new release** near the top right.
4. **Upload Your Signed AAB:** Under **App bundles**, click **Upload** and select your verified signed `mobile-release.aab` (`versionCode` 8+, `targetSdk=37`).
* *Verify:* Wait for processing to finish, then click the bundle details arrow to confirm:
* **Target SDK** shows `37` (satisfies Google Play's Android 16 / API 36+ requirement active since August 31, 2026).
* **Memory page size** shows **Supports 16 KB**.
* **Deobfuscation file** (ProGuard/R8 mapping) is attached automatically. *(If you see a non-blocking warning about missing native debug symbols from pre-stripped third-party `.so` libraries, it will not block rollout.)*




5. **Enter Release Details:**
* **Release name:** e.g., `0.0.8 (8) — Games, Learn & Zen`
* **Release notes:** Add concise `<en-US>` user-facing notes listing the 3-pillar Front Page, Learn pillar, Zen Meditation, and Zen Tea.


6. **Review & Start Rollout:** Click **Next**, review the warnings/errors summary to confirm **0 Errors**, click **Save**, and click **Start rollout to Open testing**.
7. **Check Publishing Overview (Managed Publishing):** Look at **Publishing overview** in the left sidebar. If Managed Publishing is enabled, click **Send changes for review**—otherwise your submission stays local and never enters Google's review queue.
* *Verify:* Track status changes to **In review** (and later **Available on Google Play** for Open Testing).


8. **Inspect the Pre-Launch Report:** Once automated testing finishes under **Test and release > Testing > Pre-launch report**, review Stability, Performance, Accessibility, and Screenshots.
* *Verify:* Zero crashes, zero edge-to-edge UI overlaps, and clean rendering across test devices.



---

## Phase 5: Promote to Production

1. **Verify Production Eligibility:** If your Google Play developer account is a personal account created after November 13, 2023, ensure any required closed-testing gate (12 testers opted in continuously for 14 days) is already approved on your Dashboard before Production rollout unlocks.
2. **Promote the Exact Tested Bundle:**
* From **Test and release > Testing > Open testing**, open your active release and click **Promote release > Production**—or go to **Test and release > Production > Create new release > Add from library** and select the exact AAB already verified in Open Testing.


3. **Confirm Countries & Rollout Percentage:**
* Under **Test and release > Production > Countries/regions**, confirm your target countries are selected.
* If updating an existing live app, you can either start with a staged rollout (e.g., `20%` for 24–48 hours while watching Android Vitals / Firebase Crashlytics) or roll out to `100%`. *(Staged rollout percentages are unavailable for a first-ever Production release, which publishes at 100%.)*


4. **Submit for Review:** Click **Next**, confirm **0 Errors**, click **Save**, and select **Start rollout to Production** (then click **Send changes for review** in **Publishing overview** if Managed Publishing is on).
* *Verify:* Production shows **In review**. Because you added the Health/Wellness declaration, allow up to **7 days** for review. Once approved and live, the old API 35 target SDK warning clears automatically.