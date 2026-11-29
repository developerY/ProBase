
## Role, Objective & Scope

You are a Staff Android Release Engineer taking the **GotMind** app (`applications/gotmind`, application ID `com.zoewave.probase.gotmind`, currently `versionCode 7` / `versionName 0.0.7`) from Open Testing readiness to Google Play Production.

* **In-scope modules:** `apps/mobile`, `features/games`, `features/memblox`, `features/mindwave`, `features/leaderboard`, `features/settings`, `model`, `data`, `database`, `analytics`, `Docs/`, and the relevant convention plugin under `build-logic/`.


* **Architecture context:** Modular MVVM + Hilt + Room 3 (`GotMindDatabase`, v1, three score tables) + DataStore (`AppSettingsRepository`) + Navigation 3 + Firebase Analytics/Crashlytics (`composetemplate.android.application.firebase`).


* **Working method:** Inspect the actual codebase before editing. Implement changes in small, logical commits grouped by phase, run all verification commands after each phase, and do not fabricate command outputs.

## Non-Negotiable Product Decisions (Do Not Revert)

1. **Keep `minSdk 34`:** The app intentionally targets latest phones only.


2. **Keep manual Android Studio release signing:** Do not add a Gradle `signingConfig` or commit keystore credentials.


3. **Keep the two-game + placeholder UX:** Shipping playable **MemBlox** and **SoundMind** alongside disabled gray placeholder buttons (**GotMind Classic**, **NeuroLogic**, **PulseCheck**) is intentional. Do not delete or rewrite the unreachable Classic `GameScreen`/`GameViewModel` stubs unless they cause build or lint errors.



## Phase 1: Production Blockers (Fix First)

### 1.1 Resolve 16 KB Page-Size Packaging Contradiction

* Inspect `build-logic/convention/src/main/kotlin/.../AndroidApplicationConventionPlugin.kt`, where `packaging.jniLibs.useLegacyPackaging` is set to `false` and immediately overwritten with `true`.


* Resolve this to a single intentional configuration (`useLegacyPackaging = false` for 16 KB-aligned uncompressed native libraries on AGP 8.5.1+) and remove the stale contradictory comment.


* Audit all native `.so` libraries packaged into the release AAB/APK (including transitive dependencies such as SQLCipher or Tink referenced in `proguard-rules.pro`) to ensure full compliance with Google Play's Android 15+ 16 KB memory page-size requirement (since this app targets SDK 37 and latest phones, and Google Play blocks non-compliant updates starting February 1, 2027).



### 1.2 Build the Automated Test Suite (Currently 0 Tests Across 55 Kotlin Files)

Add unit and instrumentation tests across the GotMind modules, building on the existing `testImplementation(libs.junit)` declarations:

* **MemBlox engine unit tests (`BaseMemBloxEngine`, 546 lines):** Cover initial state, grid/sequence generation, valid/invalid moves, power-up effects, scoring math, level progression, game-over transitions, and reset behavior.


* **MindWave / SoundMind engine unit tests (`BaseMindWaveEngine`, 278 lines):** Cover state transitions, scoring, round/level handling, failure states, and game-over transitions.


* **ViewModel unit tests (`MemBloxViewModel`, `MindWaveViewModel`, `SettingsViewModel`):** Verify state flows, user event handling, analytics event dispatch (`game_start`, `power_up_used`, `game_over`, `mindwave_game_over`, `engine_swapped`), and safe settings updates.


* **DataStore repository unit tests (`AppSettingsRepository`):** Verify default values for all preferences, round-trip writes/reads, and fallback safety when stored enum strings are corrupt, blank, or renamed.


* **Room database & repository tests (`GotMindDatabase`):** Test entity-to-model mapping, inserts/queries/ordering across all three score tables, and migration readiness (using Room's `MigrationTestHelper` once schema export is enabled).


* **Compose UI / Navigation smoke tests (`src/androidTest`):** Verify app launch, Navigation 3 routing across Games hub, MemBlox, SoundMind, Leaderboard, and Settings, plus disabled state assertions for the three placeholder game buttons.



## Phase 2: High-Priority Fixes (Required Before Open Testing / Production)

1. **Remove unused `POST_NOTIFICATIONS` permission:** Delete `POST_NOTIFICATIONS` from `apps/mobile/src/main/AndroidManifest.xml` (no notification, channel, alarm, or WorkManager code exists). Confirm `com.google.android.gms.permission.AD_ID` remains explicitly removed.


2. **Fix hardcoded About version:** Replace the hardcoded `GotMind v1.0.0` string in `features/settings/.../values/strings.xml` with dynamic version resolution from `PackageManager` or `BuildConfig` so it matches `versionName` (`0.0.7` or the bumped release version).


3. **Add in-app Privacy Policy link:** Add a clickable Privacy Policy entry in Settings > About pointing to the hosted privacy policy URL, fulfilling the in-app visibility commitment in `Docs/Privacy_Policy.md` while keeping the Firebase installation ID visible for `Docs/Data_Deletion_Instructions.md`. (If the hosted URL is not yet defined in the repo, introduce a clearly marked constant/string resource and flag it in your final report.)


4. **Harden DataStore enum parsing:** In `data/.../AppSettingsRepository.kt`, replace all six bare `valueOf(...)` calls with `runCatching { EnumClass.valueOf(raw) }.getOrDefault(defaultValue)` so a corrupt or renamed preference cannot crash app startup.


5. **Eliminate destructive DB migration risk:** Review `fallbackToDestructiveMigration()` in `database/.../DatabaseModule.kt` and `GotMindDatabase.kt`. Enable `exportSchema = true`, commit the v1 Room schema JSON, and replace or guard `fallbackToDestructiveMigration()` so future schema upgrades preserve users' Hall of Fame scores.


6. **Remove unused AI asset pack:** Remove `assetPacks += :features:ai:model_pack` from `apps/mobile/build.gradle.kts` (the 20 KB pack contains only `download_model.sh`/`getGemma.sh` scripts for an unused AI feature), or document an explicit justification if another module requires it.


7. **Rename SoundMind string resource:** Rename `games_placeholder_1` to `games_soundmind` across string resources and `features/games/.../GamesScreen.kt`.


8. **Sync Play Store listing copy:** Update `Docs/PlayStore.md` so the app description covers both shipped games—**MemBlox** and **SoundMind (MindWave)**—instead of MemBlox alone.



## Phase 3: Medium & Low-Priority Hardening

1. **Fix Light/Dark theme support:** Replace hardcoded dark surfaces (`Color(0xFF0F0F0F)`, `0xFF1E1E1E`, etc.) in `MainActivity.kt`, `SettingsScreen.kt`, `LeaderboardScreen.kt`, and game screens with `MaterialTheme.colorScheme` tokens so the Light theme picker visibly works.


2. **Audit backup rules:** Review `allowBackup="true"` in `AndroidManifest.xml`, add `dataExtractionRules` / `fullBackupContent` XML if caches or installation IDs should be excluded, and document expected Room DB + DataStore restore behavior.


3. **Surface Firebase ID lookup failures:** In `analytics/.../FirebaseAnalyticsHelper.kt`, record non-fatal exceptions to Crashlytics inside `getFirebaseId()` before falling back to `"Unknown"`.


4. **Resolve `MindWaveEvent.NextLevel` no-op:** In `features/mindwave/.../MindWaveViewModel.kt`, either wire `MindWaveEvent.NextLevel` to the engine or remove the dead event.


5. **Defer mid-game engine swaps:** Update `features/memblox/.../MemBloxViewModel.kt` so changing the persisted engine type in Settings does not wipe an active game in progress; defer engine recreation until the current game ends or is explicitly restarted.


6. **Document manual signing & verify repo hygiene:**
* Document the exact Android Studio manual signing workflow (key alias, `GotMind.jks` storage location, and pre-upload verification via `jarsigner -verify` or `bundletool`) alongside `Docs/PlayStore/Release/Release.md`.


* Confirm `.gitignore` excludes all `*/build/` outputs and verify that `google-services.json` (5 client entries under shared `android-zoewave`) is intentionally scoped.





## Phase 4: Automated Checks, Build Verification & Testing Gates

Run and report the exact pass/fail outcome of every check below:

### 4.1 Static Analysis & Hygiene Checks

* Run Android Lint on the release variant: `./gradlew :applications:gotmind:apps:mobile:lintRelease` (adjust Gradle task path to match repo `settings.gradle.kts`).
* Verify zero debug leftovers or leaked secrets across `applications/gotmind` (`Log.d`, `println`, `TODO`/`FIXME`, hardcoded API keys/passwords).


* Verify `versionCode` is bumped strictly above every previous Play track upload per `Docs/PlayStore/Release/Release.md`.



### 4.2 Automated Tests

* Run all unit tests across every GotMind module (e.g., `./gradlew testDebugUnitTest` / `testReleaseUnitTest`) and ensure 100% pass rate.
* Run instrumentation tests (`./gradlew connectedDebugAndroidTest`) if an emulator/device is available; otherwise provide the exact command and note them as pending on-device execution.

### 4.3 Release Artifact & R8/Profile Verification

* Build the release bundle (`./gradlew bundleRelease`) and verify:
* `mobile-release.aab` builds cleanly with R8 (`isMinifyEnabled`) and resource shrinking enabled.


* ProGuard `mapping.txt` is generated and rules cover Serialization, SQLCipher, and Tink.


* `baseline.prof` is present inside `BUNDLE-METADATA`.





### 4.4 16 KB Page-Size Verification

* Check bundle configuration: run `bundletool dump config --bundle=<path-to-aab>` and confirm `PAGE_ALIGNMENT_16K` is reported.
* Inspect native binaries: extract `.so` files from `lib/arm64-v8a` and `lib/x86_64` (if any exist) and run `llvm-objdump -p` or Google's `check_elf_alignment.sh` to verify every ELF `LOAD` segment is aligned to `2**14` (16384 bytes).
* Verify APK alignment: generate a universal APK via `bundletool` and run `zipalign -c -P 16 -v 4 <apk>`.
* Provide the exact 16 KB emulator/device runtime check commands: confirm `adb shell getconf PAGE_SIZE` returns `16384` before installing and smoke-testing the release build.

### 4.5 Manual QA & Play Console Pre-Flight Checklist

Produce a concise execution checklist for the human release manager covering:

* Signing the release AAB in Android Studio and verifying the signature (`jarsigner -verify -verbose -certs <aab>`).


* Smoke-testing the signed release build on both a 16 KB Android 15+ device/emulator and a large-screen device (verifying adaptive navigation paths, Light/Dark theme switching, MemBlox + SoundMind gameplay, Leaderboard persistence across restarts, and Settings > About version + Privacy Policy link + Firebase ID).


* Confirming a test non-fatal/crash report appears in Firebase Crashlytics with deobfuscated stack traces (`mapping.txt` uploaded).
* Confirming Google Play Console Data Safety declarations match local-first storage, `AD_ID` removal, Analytics/Crashlytics collection, and the hosted Privacy Policy + Data Deletion URLs.


* Verifying screenshots and listing copy match the current UI before promoting from Open Testing to Production.



## Phase 5: Required Final Output

When finished, output:

1. **Change Summary Table:** Every modified/added file, its phase/item, and why it changed.
2. **Test & Verification Log:** Exact commands run, pass/fail status, test counts, and 16 KB verification results.
3. **Remaining Human Actions:** Any steps that require manual execution (hosted privacy policy URL, Android Studio signing, Play Console upload, on-device smoke test).
4. **Updated `Production_Readiness.md`:** Refresh the scorecard, checklist, and Go/No-Go verdict based on actual verified results.

---