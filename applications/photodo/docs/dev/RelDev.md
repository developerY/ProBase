# STRICT ENGINEERING RUNBOOK: PhotoDo Alpha Punch List + Full E2E Verification

You are executing a production-critical alpha stabilization pass on **PhotoDo** (`applications/photodo`).
Treat every rule below as a hard compiler error. **Do not improvise, do not batch tasks, and do not skip checkpoints.**

---

## 0. NON-NEGOTIABLE GUARDRAILS (READ FIRST)

1. **ONE TASK AT A TIME.** You MUST complete Task `N` (Read → Edit → Compile → Test → Verify → Print Checkpoint Report) before reading or editing files for Task `N+1`.
2. **READ BEFORE WRITING.** Never guess file paths, class names, imports, or signatures. Always locate and read the full target file AND its callers before editing.
3. **HARD SCOPE FENCE:**
   - **ALLOWED:** Files inside `applications/photodo/**`, plus `scripts/test_photodo_e2e.sh` ONLY during Phase 5.
   - **STRICTLY FORBIDDEN (DO NOT TOUCH):**
     - Shared modules: `:core/*`, `:features/*`, `core/**`, `features/**`
     - Build/project config: `build-logic/**`, `gradle/**`, `settings.gradle*`, `build.gradle*` (unless a PhotoDo test module strictly lacks a test dependency—stop and ask first), signing configs, `minSdk`/`targetSdk`, `versionCode`/`versionName`
     - Database/persistence policies: Room migrations/schemas, `backup_rules.xml`, `data_extraction_rules.xml`
     - Play Store docs, Firebase project config (`google-services.json`), sibling apps (`applications/ashbike`, `kocolor`, `seaweed`, `goswift`, `gotmind`).
4. **NO CHEATING ON TESTS OR LINT:**
   - NEVER add `@Ignore`, comment out failing assertions, delete existing tests, add `lint-baseline.xml`, or set `abortOnError = false`.
   - NEVER strip `android.permission.CAMERA` from PhotoDo—PhotoDo is a camera app.
   - NEVER hardcode API keys, put `?key=` in URLs, or log keys/headers/URLs.
   - NEVER leave `Log.d`, `println`, `TODO`, or `FIXME` in `applications/photodo/**/src/main/**/*.kt`.
5. **PROOF OR IT DID NOT HAPPEN.** Every checkpoint MUST print:
   - Exact files modified (`git diff --stat`)
   - Exact verification commands run and their real pass/fail output
   - Explicit confirmation that zero forbidden files were touched (`git status --porcelain`).
6. **STOP-ON-FAILURE RULE.** If a Gradle task or test fails, diagnose and fix the root cause in up to 3 focused attempts. If still failing after 3 attempts, **STOP**, show the exact error log, and do NOT proceed to the next task or hack around the error.

---

## PHASE 0 — BASELINE SNAPSHOT (NO CODE EDITS ALLOWED)

Before modifying a single line of code:

1. Run and record the output of:
   ```bash
   git status --porcelain
   git rev-parse --abbrev-ref HEAD && git rev-parse --short HEAD
   ```
2. Verify all target files exist and print their exact paths using `find applications/photodo`:
   - `SmartAdviceEngine.kt`, `SmartAdviceViewModel.kt`, `CloudCaptureEngineImpl.kt`
   - `DataStoreAppSettingsRepository.kt`
   - `apps/mobile/src/main/AndroidManifest.xml`, `PhotoDoSyncListenerService.kt`, `PhotoDoSyncEngine.kt`
   - `TaskDetailScreen.kt`, `TaskDetailViewModel.kt`, `MainActivity.kt`
   - `ComposeFileProvider.kt`, `ThemeSettingsCardAI.kt`
   - `SettingsEvent.kt`, `SettingsUiState.kt`, `SettingsViewModel.kt`
   - Existing tests: `TasksViewModelTest`, `TaskDetailViewModelTest`, `HomeViewModelTest`
3. Run the existing baseline unit tests to prove the starting state:
   ```bash
   ./gradlew :applications:photodo:apps:mobile:testDebugUnitTest
   ```

**CHECKPOINT 0 (MUST PRINT BEFORE PHASE 1):**
- Repo branch, commit, and clean/dirty file list.
- Exact resolved file path for every file listed above (flag any missing/renamed file immediately).
- Baseline unit test result (pass/fail count).

---

## PHASE 1 — P0 FIXES (BROKEN / WRONG BEHAVIOR)

### Task 1: Fix `SmartAdviceEngine` ignoring the user's BYOK key
- **Read first:** `SmartAdviceEngine.kt`, `SmartAdviceViewModel.kt`, `CloudCaptureEngineImpl.kt`, and `apps/mobile/proguard-rules.pro`.
- **Exact requirements:**
  1. Both `getAdvice()` and `askQuestion()` currently accept `apiKey` but ignore it and call `Firebase.ai(GenerativeBackend.googleAI())`.
  2. Replace the Firebase AI call with a direct HTTPS request to `generativelanguage.googleapis.com` (matching the pattern/HTTP stack used by `CloudCaptureEngineImpl`).
  3. **CRITICAL SECURITY REQUIREMENT:** Pass the user's API key via the HTTP header `x-goog-api-key: <apiKey>`. **DO NOT** append `?key=` to the URL query string (prevents leaks in logs/proxies/Crashlytics).
  4. Handle blank/missing keys cleanly (return a typed error/state—never make a network call with an empty key) and handle HTTP 400/401/403/429/network timeouts with a readable error message (never hang indefinitely).
  5. **R8 SAFETY:** Ensure any request/response JSON DTOs used by `SmartAdviceEngine` are R8-safe (e.g., `@Serializable` with kotlinx.serialization or `@Keep` / manual `JSONObject` parsing) so minified release builds do not strip fields.
  6. Never log the `apiKey`, request headers, or raw auth strings.
  7. **DO NOT** edit `:core/.../BYOKLiveAiRepository.kt` (record it for the shared-module handoff list).
- **Verification commands:**
  ```bash
  rg -n "Firebase\.ai|\?key=" applications/photodo/features/smartadvice/
  ./gradlew :applications:photodo:features:smartadvice:compileDebugKotlin :applications:photodo:features:smartadvice:testDebugUnitTest
  ```
- **CHECKPOINT 1:** Confirm `rg` returns 0 matches for `Firebase.ai` and `?key=`, confirm `x-goog-api-key` header is used, print `git diff --stat`, and confirm Gradle PASSED.

---

### Task 2: Replace retired `"gemini-1.5-flash"` default and centralize model constant
- **Read first:** Every hit from:
  ```bash
  rg -n "gemini-1\.5|gemini-2\.5" applications/photodo/
  ```
- **Exact requirements:**
  1. `gemini-1.5-flash` and `gemini-2.5-flash` are retired. Create ONE single source of truth constant inside PhotoDo (e.g., `PhotoDoAiDefaults.DEFAULT_MODEL = "gemini-3.5-flash-lite"` — or `"gemini-4-hydrogen"` if general-purpose reasoning is preferred; pick ONE and document it in a 1-line KDoc comment).
  2. Wire `SmartAdviceEngine` (all defaults), `SmartAdviceViewModel` (all fallbacks), and `DataStoreAppSettingsRepository` (DataStore default) to reference this single constant.
  3. **DO NOT** edit the shared `AiConfigurationCard` outside `applications/photodo` (record it for the shared-module handoff list).
- **Verification commands:**
  ```bash
  rg -n "gemini-1\.5|gemini-2\.5" applications/photodo/ --glob '!**/build/**' --glob '!**/*.md'
  ./gradlew :applications:photodo:features:smartadvice:compileDebugKotlin :applications:photodo:data:compileDebugKotlin :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT 2:** Confirm 0 hits for retired models in PhotoDo Kotlin code, show the single constant location, print `git diff --stat`, and confirm Gradle PASSED.

---

### Task 3: Fix stale phone sync intent filter `/photodo/task_update/`
- **Read first:** `applications/photodo/apps/mobile/src/main/AndroidManifest.xml`, `PhotoDoSyncListenerService.kt`, and all Wearable manifest/service files under `applications/photodo/apps/wear/`.
- **Run audit first:**
  ```bash
  rg -n "/photodo/" applications/photodo/ --glob '!**/build/**'
  ```
- **Exact requirements:**
  1. Remove the orphaned `/photodo/task_update/` `DATA_CHANGED` intent filter from the phone manifest so it aligns with the paths actually handled (`/photodo/sync_state`, plus `/photodo/request_sync` if handled on phone).
  2. Double-check `android:path` vs. `android:pathPrefix` on every `<data>` tag in the phone and wear manifests so valid `/photodo/sync_state` and `/photodo/request_sync` paths are NOT accidentally filtered out.
  3. Every declared Wearable path must have BOTH a sender and a handler.
- **Verification commands:**
  ```bash
  rg -n "/photodo/" applications/photodo/ --glob '!**/build/**'
  ./gradlew :applications:photodo:apps:mobile:processReleaseMainManifest :applications:photodo:apps:wear:processReleaseMainManifest
  ```
- **CHECKPOINT 3:** Print a clean table mapping every `/photodo/*` path to its Sender file and Handler file (zero orphans), print `git diff --stat`, and confirm both manifest merges PASSED.

---

### Task 4: Fix silent camera permission denial in `TaskDetailScreen.kt`
- **Read first:** `TaskDetailScreen.kt` (around `permissionLauncher`) and read (do NOT edit) `:features/camera` `CameraScreen` to understand the existing camera rationale flow so you do not create duplicate prompts.
- **Exact requirements:**
  1. Fix the empty `else` branch in `permissionLauncher` inside `TaskDetailScreen.kt`.
  2. Track whether camera permission has already been requested at least once (e.g., `rememberSaveable { mutableStateOf(false) }`), because `shouldShowRequestPermissionRationale()` returns `false` BOTH before the first request AND after permanent denial ("Don't ask again").
  3. Behavior matrix:
     - First denial (`shouldShowRequestPermissionRationale == true`): show a Snackbar explaining the camera is needed to attach task photos, with a **Retry** action that re-launches the permission request.
     - Permanent denial (`hasRequested && !shouldShowRequestPermissionRationale`): show a Snackbar with an **Open Settings** action that opens `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` for `context.packageName`.
  4. Keep one unified permission path—do not stack two rationale dialogs.
- **Verification commands:**
  ```bash
  ./gradlew :applications:photodo:apps:mobile:features:tasks:compileDebugKotlin :applications:photodo:apps:mobile:features:tasks:testDebugUnitTest
  ```
- **CHECKPOINT 4:** Show the exact `permissionLauncher` diff, confirm no empty `else` branch exists, and confirm Gradle PASSED.

---

### Task 5: Fix hardcoded analytics `app_id` in `MainActivity.kt`
- **Read first:** `applications/photodo/apps/mobile/src/main/java/com/zoewave/probase/photodo/mobile/MainActivity.kt`.
- **Exact requirements:**
  1. Replace `"com.zoewave.probase.photodo.mobile"` with `BuildConfig.APPLICATION_ID` (ensure the correct PhotoDo mobile `BuildConfig` import is used).
- **Verification commands:**
  ```bash
  rg -n "com\.zoewave\.probase\.photodo\.mobile" applications/photodo/ --glob '!**/build/**'
  ./gradlew :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT 5:** Confirm `app_id` uses `BuildConfig.APPLICATION_ID`, print `git diff --stat`, and confirm Gradle PASSED.

---

## PHASE 2 — P1 DEAD CODE & HYGIENE

### Task 6: Delete `ComposeFileProvider.kt`
- **Read & verify zero callers first:**
  ```bash
  rg -n "ComposeFileProvider" . --glob '!**/build/**' --glob '!**/.git/**'
  ```
- **Exact requirements:** If zero callers exist outside the file itself, delete `ComposeFileProvider.kt`. (If a caller IS found, stop and report it instead of deleting.)
- **Verification commands:**
  ```bash
  rg -n "ComposeFileProvider" . --glob '!**/build/**' --glob '!**/.git/**'
  ./gradlew :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT 6:** Confirm 0 references across the repo and Gradle PASSED.

---

### Task 7: Delete `ThemeSettingsCardAI.kt`
- **Read & verify zero callers first:**
  ```bash
  rg -n "ThemeSettingsCardAI" . --glob '!**/build/**' --glob '!**/.git/**'
  ```
- **Exact requirements:** If zero callers exist outside the file itself, delete `ThemeSettingsCardAI.kt`.
- **Verification commands:**
  ```bash
  rg -n "ThemeSettingsCardAI" . --glob '!**/build/**' --glob '!**/.git/**'
  ./gradlew :applications:photodo:apps:mobile:features:settings:compileDebugKotlin :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT 7:** Confirm 0 references across the repo and Gradle PASSED.

---

### Task 8: Remove unwired key/AI plumbing in PhotoDo Settings
- **Read first:** `SettingsEvent.kt`, `SettingsUiState.kt`, `SettingsViewModel.kt`, `SettingsScreen.kt`, and grep the entire repo for `OnGeminiApiKeyChanged`, `OnAiEnabledToggled`, and `isApiKeySet`:
  ```bash
  rg -n "OnGeminiApiKeyChanged|OnAiEnabledToggled|isApiKeySet" applications/photodo/ --glob '!**/build/**'
  ```
- **Exact requirements:**
  1. Confirm the live AI UI is the shared `AiConfigurationCard` reading/writing `AppSettingsRepository` directly, and that the PhotoDo `SettingsEvent` / `SettingsUiState` / `SettingsViewModel` copies have NO UI writers or readers.
  2. Delete ONLY the dead unwired events, state fields, and handlers in PhotoDo Settings. Do NOT break `PhotoDoMainViewModel`, `TaskDetailViewModel`, or navigation consumers that read `AppSettingsRepository` directly.
- **Verification commands:**
  ```bash
  rg -n "OnGeminiApiKeyChanged|OnAiEnabledToggled" applications/photodo/ --glob '!**/build/**'
  ./gradlew :applications:photodo:apps:mobile:features:settings:compileDebugKotlin :applications:photodo:apps:mobile:compileDebugKotlin
  ```
- **CHECKPOINT 8:** Confirm single source of truth for AI settings, print `git diff --stat`, and confirm Gradle PASSED.

---

### Task 9: Replace deprecated `getPackageInfo(String, int)` in `SettingsViewModel.getAppVersion()`
- **Read first:** `SettingsViewModel.kt` around `getAppVersion()`.
- **Exact requirements:**
  1. Replace deprecated `packageManager.getPackageInfo(packageName, 0)` with API 33+ `PackageManager.PackageInfoFlags.of(0)` (use a `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` branch or AndroidX compat helper if module `minSdk < 33`, or direct `PackageInfoFlags.of(0)` if `minSdk >= 33`).
  2. Keep exception handling intact so a missing package never crashes Settings.
- **Verification commands:**
  ```bash
  ./gradlew :applications:photodo:apps:mobile:features:settings:compileDebugKotlin --rerun-tasks 2>&1 | grep -i "getPackageInfo" || echo "NO_DEPRECATION_WARNINGS"
  ```
- **CHECKPOINT 9:** Confirm `NO_DEPRECATION_WARNINGS` for `getPackageInfo`, print diff, and confirm Gradle PASSED.

---

### Task 10: Scrub PhotoDo-owned debug log chatter
- **Run audit first (exact pattern used by `test_photodo_e2e.sh`):**
  ```bash
  rg -n '\b(Log\.d|println)\s*\(|//\s*(TODO|FIXME)\b|ProjectDebug' applications/photodo/ --glob '!**/build/**' --glob '!**/src/test/**' --glob '!**/src/androidTest/**' --glob '*.kt'
  ```
- **Exact requirements:**
  1. Remove chatty `Log.d`, `println`, `"ProjectDebug"`, and stale `TODO`/`FIXME` comments from PhotoDo production (`src/main`) Kotlin files.
  2. Keep meaningful `Log.e(..., throwable)` calls (never remove error reporting).
  3. Double-check NO log statement prints API keys, auth headers, or raw request URLs.
  4. **DO NOT** edit `:features/camera` (`"CameraDebug ... warp pipe"`)—record it for the shared-module handoff list.
- **Verification commands:**
  ```bash
  rg -n '\b(Log\.d|println)\s*\(|//\s*(TODO|FIXME)\b|ProjectDebug' applications/photodo/ --glob '!**/build/**' --glob '!**/src/test/**' --glob '!**/src/androidTest/**' --glob '*.kt'
  ./gradlew :applications:photodo:apps:mobile:compileDebugKotlin :applications:photodo:apps:wear:compileDebugKotlin
  ```
- **CHECKPOINT 10:** Confirm 0 hits from the `rg` check and confirm both mobile and wear compile cleanly.

---

## PHASE 3 — P1 ROBUSTNESS & PERFORMANCE (WEAR SYNC)

### Task 11: Stop full-state sync rebroadcast on every DB emission
- **Read first:** `applications/photodo/data/src/main/java/com/zoewave/probase/photodo/data/PhotoDoSyncEngine.kt` and all its callers.
- **Exact requirements:**
  1. Debounce/conflate rapid database emissions (e.g., `debounce(500L)` or appropriate window + `collectLatest`) so rapid edits coalesce instead of waking the radio on every keystroke.
  2. Compute a deterministic content hash/digest of the sync payload **BEFORE** attaching any `timestamp` field. Skip calling `putDataItem` when the content hash matches the last successfully sent hash (still allow explicit manual "Sync Now" to force a refresh if supported).
  3. Ensure all bitmap decoding/resizing/compression runs strictly off the main thread (`withContext(Dispatchers.Default)` / `Dispatchers.IO`).
- **Verification commands:**
  ```bash
  ./gradlew :applications:photodo:data:compileDebugKotlin :applications:photodo:data:testDebugUnitTest
  ```
- **CHECKPOINT 11:** Explain the exact debounce window, pre-timestamp hash comparison, and dispatcher used; print `git diff --stat`; confirm Gradle PASSED.

---

### Task 12: Cap sync payload growth (Wear `DataClient` 100 KB compliance)
- **Read first:** `PhotoDoSyncEngine.kt` (specifically how thumbnails/photos and `DataMap` entries are built).
- **Exact requirements:**
  1. Wear OS `DataClient` enforces a hard **100 KB** limit per `DataItem`. Verify thumbnails are attached as Wearable `Asset` objects (NOT raw `ByteArray`s embedded directly inside the `DataMap` JSON/fields).
  2. Add explicit, documented constants capping:
     - Maximum number of photo assets per broadcast (preferring the **most-recent** photos).
     - Safe metadata payload size guard (well under 100 KB) so oversized libraries (e.g., 200+ projects × 5 assets) sync metadata cleanly without OOM, `DataItem` rejection, or dropped syncs.
  3. Keep pure mapping/capping helper functions testable from JVM unit tests (no Android framework `BitmapFactory` required for the pure cap/mapping logic).
- **Verification commands:**
  ```bash
  ./gradlew :applications:photodo:data:compileDebugKotlin :applications:photodo:apps:mobile:compileDebugKotlin :applications:photodo:apps:wear:compileDebugKotlin
  ```
- **CHECKPOINT 12:** State the exact asset cap and metadata budget constants, print `git diff --stat`, and confirm mobile, wear, and data compile cleanly.

---

## PHASE 4 — MANDATORY UNIT TESTS (V8 + WEAR COVERAGE)

Write clean, fast, deterministic JVM unit tests (zero `@Ignore`, zero flaky `Thread.sleep`—use `kotlinx.coroutines.test.runTest` and `StandardTestDispatcher` / `advanceTimeBy`).

1. **`SmartAdviceEngineTest`** (under `applications/photodo/features/smartadvice/src/test/...`):
   - Attaches the user's API key in the `x-goog-api-key` header.
   - URL does NOT contain `?key=`.
   - Uses `PhotoDoAiDefaults.DEFAULT_MODEL` when no override is supplied.
   - Blank API key fails cleanly without making a network request.
   - Non-200 / invalid key HTTP response returns a readable error (does not throw uncaught or hang).
2. **`PhotoDoSyncEngineTest`** (under `applications/photodo/data/src/test/...`):
   - `mapToSyncModels` maps categories/projects/tasks accurately.
   - Rapid emissions coalesce (e.g., 5 rapid edits trigger 1 broadcast, not 5).
   - Identical content hash skips redundant `putDataItem` broadcasts.
   - Oversized library (e.g., 200 projects × 5 photos) enforces the max asset cap, keeps most-recent photos, and stays under the 100 KB metadata budget.
3. **`SettingsViewModelTest`** (under `applications/photodo/apps/mobile/features/settings/src/test/...`):
   - Tests the surviving `SettingsViewModel` event handlers post Task 8 and `getAppVersion()`.
4. **Wear OS ViewModel tests** (under `applications/photodo/apps/wear/.../src/test/...`):
   - Check if Wear OS modules already have unit tests. If `0` exist, add real unit tests for Wear Home/Project/Task ViewModels (because `test_photodo_e2e.sh` fails if Wear OS executes 0 unit tests).
5. **Run ALL existing + new PhotoDo unit tests:**
   ```bash
   ./gradlew \
     :applications:photodo:apps:mobile:testDebugUnitTest \
     :applications:photodo:apps:wear:testDebugUnitTest \
     :applications:photodo:data:testDebugUnitTest \
     :applications:photodo:features:smartadvice:testDebugUnitTest \
     :applications:photodo:apps:mobile:features:settings:testDebugUnitTest \
     :applications:photodo:apps:mobile:features:tasks:testDebugUnitTest \
     :applications:photodo:apps:mobile:features:home:testDebugUnitTest
   ```
   (Also run any other `:applications:photodo:*:testDebugUnitTest` modules present.)

- **CHECKPOINT 13:** Print the exact test class names, total tests executed, failures (`0`), errors (`0`), skipped (`0`), and Wear OS test count (`> 0`).

---

## PHASE 5 — REPAIR STALE GOTMIND ASSERTIONS IN `scripts/test_photodo_e2e.sh`

`scripts/test_photodo_e2e.sh` currently has copy-paste leftovers from GotMind (`MemBlox`/`SoundMind`/`MindWave`). Fix ONLY those broken PhotoDo assertions—do NOT weaken security, lint, 16 KB ELF, or R8 checks:

1. **Line ~133 (`OUT_OF_SCOPE`):** Replace `photodo` with `gotmind` in the out-of-scope regex so PhotoDo edits are recognized as IN scope.
2. **Line ~395 (`BANNED_PERMS`):** Remove `"android.permission.CAMERA"` from `BANNED_PERMS` (PhotoDo requires Camera). Keep `AD_ID`, `ACCESS_ADSERVICES_*`, `POST_NOTIFICATIONS`, Location, Storage, Mic, and AICore banned. Add a positive check verifying `android.permission.CAMERA` IS present (if required by PhotoDo's merged manifest—inspect the merged manifest first).
3. **Section 5 (PhotoDo-specific code checks):** Remove the stale `MindWaveEvent.NextLevel` / `features/mindwave` check and replace it with PhotoDo alpha invariants:
   - Fail if `gemini-1.5-flash` or `gemini-2.5-flash` appears in `applications/photodo/**/*.kt`.
   - Fail if `?key=` appears in `SmartAdviceEngine.kt`.
   - Fail if `/photodo/task_update/` still appears in `AndroidManifest.xml`.
   - Fail if `com.zoewave.probase.photodo.mobile` is hardcoded as `app_id` in `MainActivity.kt`.
4. **Line ~500 (`PRIV_URL`):** Include `${PHOTODO_DIR}/apps/mobile/features/settings` in the search paths so the wired Privacy Policy URL is found.
5. **Line ~580 (`CORE_R8_HITS`):** Replace `BaseMemBloxEngine|BaseMindWaveEngine` with real PhotoDo classes (`SmartAdviceEngine|PhotoDoSyncEngine|AppSettingsRepository|PhotoDoDatabase|FirebaseAnalyticsHelper`).
6. **Section 11 (Manual Sign-Offs & Header Comments):** Update stale `MemBlox + SoundMind` references to PhotoDo verification flows (BYOK SmartCapture/SmartAdvice, Camera permission flow, Phone↔Wear sync, Theme + Animations-off).

- **Verification commands:**
  ```bash
  bash -n scripts/test_photodo_e2e.sh
  git diff scripts/test_photodo_e2e.sh
  ```
- **CHECKPOINT 14:** Confirm `bash -n` exits 0 and print a concise bullet list of each script fix.

---

## PHASE 6 — FINAL FULL-SYSTEM END-TO-END TEST & RELEASE VERIFICATION

Run the complete end-to-end verification pipeline in exact order:

### Step 6.1: Scope & Hygiene Gate
```bash
git status --porcelain
git diff --stat
```
**ASSERT:** Zero modified files outside `applications/photodo/**` and `scripts/test_photodo_e2e.sh`. If any forbidden file was touched, revert it immediately and re-run Phase 4.

### Step 6.2: Full Automated E2E Suite (Gradle + All Unit Tests + Lint Release + R8 Bundle + 16 KB ELF + Manifest Audit)
```bash
./scripts/test_photodo_e2e.sh
```
- **TARGET:** `FAIL: 0` (exit code `0`).
- If ANY check fails:
  - Read the exact failure line.
  - Fix the genuine root cause (NEVER disable or weaken a valid check).
  - Re-run `./scripts/test_photodo_e2e.sh` until `FAIL: 0`.
- Pay special attention to:
  - `lintRelease` (0 Fatal, 0 Error)
  - `bundleRelease` for both `:apps:mobile` and `:apps:wear`
  - R8 `mapping.txt` proving PhotoDo core classes and Nav3 routes survived minification
  - 16 KB ELF alignment check on all 64-bit `.so` files
  - Merged release manifest (`minSdk`, `targetSdk >= 35`, `debuggable != true`, `AD_ID` absent, `POST_NOTIFICATIONS` absent)

### Step 6.3: On-Device Instrumented & Cold-Launch Smoke Test (If ADB Device/Emulator Connected)
Check if an authorized device or emulator is attached (`adb devices`).
- If connected, run:
  ```bash
  ./scripts/test_photodo_e2e.sh --device
  ```
- If NO device is connected, explicitly mark Step 6.3 as `SKIPPED (no adb device attached)`—do NOT fabricate device test results.

### Step 6.4: Final Sign-Off Deliverable (REQUIRED FORMAT)

Output a structured final report containing ALL four sections below:

1. **Punch List Scorecard (Tasks 1–12):** Table showing Task #, Status (`DONE` / `BLOCKED`), Exact Files Changed, and Verification Proof.
2. **Full-System E2E Output:** Paste the verbatim `FINAL END-TO-END SCOREBOARD` (`PASS / FAIL / WARN / MANUAL`) and JUnit module breakdown from `./scripts/test_photodo_e2e.sh`.
3. **Alpha Device QA Checklist (V1–V7):** Ready-to-run manual verification table for the owner to run on a physical phone + Wear OS watch using the minified release build (covering V1 fresh install/process death, V2 BYOK SmartCapture + SmartAdvice on default model + invalid key, V3 first deny + permanent deny settings deep-link, V4 phone→watch sync + BT off/on recovery, V5 dark/light/palette/animations-off, V6 rotation + Don't Keep Activities, V7 minified release R8 DTO/sync check + forced Crashlytics test crash).
4. **Shared-Module Handoff Tickets (Untouched by Design):**
   - **Shared #1:** `:core/.../BYOKLiveAiRepository.kt` (unused `apiKey` pattern; should use `x-goog-api-key` header)
   - **Shared #2:** Shared `AiConfigurationCard` (still lists retired Gemini 1.5 / 2.5 models)
   - **Shared #3:** `:features/camera` (`"CameraDebug ... warp pipe"` debug logs)
   - Plus any new shared-module issues discovered during this pass (with exact file path and line number).