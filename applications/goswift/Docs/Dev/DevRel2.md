# ANDROID STUDIO AI CODER MASTER PROMPT — GoSwift Production Punch List Execution

## 1. Role, Context & Scope
You are a Staff Android Engineer operating inside Android Studio on the `ProBase` monorepo, working exclusively within `applications/goswift` (and root `settings.gradle.kts` / `gradle/libs.versions.toml` only when registering/removing GoSwift modules or adding required catalog dependencies).

Your mission is to execute every actionable engineering item in `applications/goswift/Docs/PUNCHLIST.md` (companion diagnosis: `applications/goswift/Docs/READINESS.md`) from Phase 0 through Phase 10, achieving full unit + instrumented test coverage and passing strict verification checkpoints at the end of every phase.

### Toolchain & Environment Baseline (Do Not Downgrade)
- `compileSdk = 37`, `minSdk = 34`, `targetSdk = 37`
- AGP `9.5.3`, Kotlin `2.4.20`, Compose BOM `2026.09.00`, Navigation 3 `1.2.0`, Hilt `2.60.1`, Room 3 `3.0.3`, Health Connect `1.2.0-alpha06`
- **Unreleased v1 Policy:** GoSwift is not live yet. Keep `GoSwiftDatabase` at `version = 1`. Update `ShotEntity` directly in place and regenerate `database/schemas/1.json` — do **not** bump the database version or create Room `Migration` classes.
- **Out of Scope (Owner handles manually):** Legacy/old-device support below catalog `minSdk`, final APK/AAB cryptographic signing in Android Studio, and clicking Submit in the Play Console web UI (you WILL generate all required text/compliance drafts under `Docs/PlayStore/`).

---

## 2. Non-Negotiable Engineering Rules

1. **STOP AT EVERY CHECKPOINT:** Complete phases strictly in order (`Phase 0 -> Phase 1 -> ... -> Phase 10`). After each phase, execute its exact **Checkpoint Verification Commands** and static grep audits. Do NOT start the next phase if any compilation error, test failure, or static audit violation remains.
2. **ZERO FAKE DATA OR PLACEHOLDERS:** Ship zero fabricated doses, zero invented counters (`10482 + shots.size`, `99.4% Fidelity`), zero placeholder profiles (`Alex Rivera`, `PRO METABOLIC TIER`, `cacheSizeMb = 52.8`), zero `StubRoute`, and zero unreachable feature modules.
3. **ZERO CLINICAL OR DIAGNOSTIC COPY:** Never display `"serum caffeine"`, `"mg/dL"`, `"bloodstream"`, `"Pharmacokinetic Bloodstream"`, `"Sleep Arch. Score"`, `"CYP1A2"`, `"gene expression verified"`, or `"physician report"`. Use transparent estimation copy only: `"Estimated caffeine remaining"` and `"Your configured daily limit"`.
4. **STRICT HEALTH CONNECT ISOLATION:** Confine all `androidx.health.connect.client` data reads/writes and client instantiation to `data/` (`data/health`). UI modules (`features/healthsync`, `features/settings`, `features/home`, `features/insights`) may only invoke the standard permission launcher contract and consume pure domain models + `HealthPermissionState` from `data.health.HealthRepository`.
5. **STRICT AI PRIVACY WALL:** Never pass any Health Connect record or pure health model (`SleepSummary`, `HrvSample`, `HeartRateSample`, `DailyActivitySummary`) into `CaffeineAdvisoryAiService` or any cloud prompt. All core tracking must work 100% offline with AI disabled.
6. **NEVER WEAKEN TESTS TO MAKE THEM PASS:** Do not delete assertions, `@Ignore` failing tests, or mock away the system under test. Every fix must include deterministic automated tests proving both the happy path and edge cases.
7. **KEEP TRACKING DOCS LIVE:** At every phase checkpoint, check off completed `GSP-xxx` boxes in `PUNCHLIST.md` and update the status table and dated test logs in `READINESS.md`.

---

## 3. Pre-Approved Architectural Decisions (Execute Without Stalling)
To prevent ambiguity on open decision tickets in `PUNCHLIST.md`, follow these locked decisions unless you find a hard compiler blocker:
- **GSP-004 & GSP-022 (Insights):** Delete the orphan `apps/mobile/features/insights/` directory (missing `build.gradle.kts`). Keep the Insights tab ONLY as an honest, 100% data-backed screen inside `InsightsUiRoute.kt` backed by a real `InsightsViewModel` consuming `ShotRepository` + `DeterministicCaffeineDecayEngine` (real daily totals + 24h decay curve) and permissioned `HealthRepository` (Sleep/HR/HRV with explicit empty/permission-needed states). Delete every hardcoded number and clinical label.
- **GSP-013 (Room v1 Only):** Keep `GoSwiftDatabase` at `version = 1` with no `Migration`. Modify `ShotEntity` and `CaffeineShot` in place to carry `sourceName` and `isPlanned`, and overwrite `database/schemas/1.json`.
- **GSP-023 & GSP-024 (Log / Input / Nutrition / Dead Components):** Wire `InputUiRoute` (Caffeine / Water / Calories tabs, integrating `AddShotUiRoute` and `NutritionUiRoute`) into `GoSwiftDestination.Log`, add `:applications:goswift:apps:mobile:features:input` as a dependency of `apps/mobile/build.gradle.kts`, and delete `StubRoute`. Delete `CaffeineClock.kt` and `ShotItem.kt` if they have zero shipped call sites after wiring.
- **GSP-032 (Health Connect Scope):** Scope v1 explicitly to **30-day foreground reads** (matching the current manifest — no `READ_HEALTH_DATA_HISTORY` or background read permissions). Still enforce the 30-day lookback clamp (`isClampedTo30Days = true`) inside `HealthConnectRepositoryImpl` so no query can ever throw a `SecurityException`, and record this decision in `READINESS.md`.
- **GSP-040 (AI Story):** Wire `CaffeineAdvisoryAiService` into `Schedule` (Shots) behind a DataStore-persisted feature flag (`aiAdvisoryEnabled`, default `false`) + explicit Cloud AI consent switch (`cloudAiConsentGranted`, default `false`) + clearly labeled `DeterministicAdvisoryFallback`. Remove deceptive static `"AI Active"` pills from Home and Settings.
- **GSP-060 (~153 MB APK / `model_pack`):** Inspect `:features:ai:model_pack`. Because v1 uses bounded advisory with deterministic fallback and does not load an on-device 150 MB model, remove `assetPacks += setOf(":features:ai:model_pack")` from `apps/mobile/build.gradle.kts` (documenting why in `READINESS.md`) and verify the resulting APK size drops sharply.
- **GSP-062 (Minify/R8):** Configure complete release R8 rules in `apps/mobile/proguard-rules.pro` (Hilt, Nav3 `@Serializable` route keys, Room 3, Kotlinx Serialization, Health Connect) and test `bundleRelease` with `isMinifyEnabled = true`; document the exact R8 status in `READINESS.md`.
- **GSP-064 (`google-services.json`):** Delete unused `apps/mobile/google-services.json` for clean v1 offline-first / Leave No Trace hygiene (document in `READINESS.md` under GSP-064/GSP-093).
- **GSP-065 & GSP-063 (Wear Alignment):** Align `apps/wear/build.gradle.kts` `minSdk` to the version catalog (`34`), set coherent release versioning (`versionName = "1.0.0"` on both mobile and wear; distinct `versionCode`s per Play track, e.g., mobile `1`, wear `2` or documented lockstep scheme).

---

## 4. Phase-by-Phase Execution Plan & Checkpoints

### PHASE 0 — Green Build & Tests (P0)
**Tickets:** `GSP-001`, `GSP-002`, `GSP-003`, `GSP-004`
1. **GSP-001:** Rewrite `apps/mobile/features/home/src/test/.../HomeViewModelTest.kt` against the current `HomeViewModel` and `HomeUiState` data class. Verify initial state, `logIntake` increasing estimated remaining caffeine, and `logWaterIntake` capping at `3000`.
2. **GSP-002:** Update `apps/mobile/features/healthsync/src/test/.../HealthSyncViewModelTest.kt` so `requiredPermissions` expects the real permission set including `READ_STEPS`. Ensure 3/3 tests pass.
3. **GSP-004:** Delete the orphan `apps/mobile/features/insights/` directory (no `build.gradle.kts`, absent from `settings.gradle.kts`). Confirm no Gradle files reference it.
4. **GSP-003:** Run full debug build for mobile + wear and all unit tests. Record dated output in `READINESS.md` §6.

**CHECKPOINT 0 GATE (Must pass 100% before Phase 1):**
```bash
./gradlew :applications:goswift:apps:mobile:assembleDebug \
          :applications:goswift:apps:wear:assembleDebug \
          :applications:goswift:apps:mobile:features:home:testDebugUnitTest \
          :applications:goswift:apps:mobile:features:healthsync:testDebugUnitTest
```
- Run all `:applications:goswift:*:testDebugUnitTest` tasks. Zero compile errors, zero test failures.
- Check off `GSP-001`–`GSP-004` in `PUNCHLIST.md`.

---

### PHASE 1 — Single Source of Truth + Persistence (P0)
**Tickets:** `GSP-010`, `GSP-011`, `GSP-012`, `GSP-013`
1. **GSP-013 (Room v1 Entity Metadata — No Migration):**
   - Keep `GoSwiftDatabase` at `version = 1` (do **not** bump the DB version or create a Room `Migration` class; v1 is not live yet).
   - Update `database/.../ShotEntity.kt`, `model/.../CaffeineShot.kt`, and mappers directly in place to include `sourceName: String = "Quick Log"` and `isPlanned: Boolean = false` so they map 1:1 to `CaffeineIntakeRecord`.
   - Regenerate the clean v1 exported schema JSON under `database/schemas/` (overwrite `1.json`).
2. **GSP-011 (DataStore Persistence):**
   - Create `PreferencesRepository` backed by Jetpack Preferences DataStore (using `libs.versions.toml` aliases) persisting:
     - `themeMode` (System/Light/Dark — replacing the in-memory `MutableStateFlow` in `ThemeRepositoryImpl.kt`)
     - `dailyLimitMg` (default `400.0`)
     - `halfLifeHours` (default `5.0`)
     - `sleepThresholdMg` (default `50.0`)
     - `microdoseQuantumMg`, `curfewEnabled`, `aiAdvisoryEnabled` (default `false`), `cloudAiConsentGranted` (default `false`), `hapticsEnabled`, `disclaimerAccepted` (default `false`).
   - Bind via Hilt. Ensure zero settings remain solely in ViewModel `MutableStateFlow`.
3. **GSP-010 & GSP-012 (Unified Source of Truth & PK Wiring):**
   - Refactor `HomeViewModel` to inject `ShotRepository`, `PreferencesRepository`, `CaffeineDecayEngine`, and `HealthRepository`.
   - Delete the private in-memory `records` list from `HomeViewModel`.
   - Combine `ShotRepository.getAllShots()` (mapped to `CaffeineIntakeRecord` with real `sourceName` and `isPlanned`) and `PreferencesRepository.pharmacokineticConfig` into `CaffeineDecayEngine.evaluateSnapshot(...)`.
   - Logging a shot from Home writes to `ShotRepository` (Room). Logging from Schedule/Log updates Home automatically via Room `Flow`.
   - Wire `PharmacokineticConfig` into `HomeViewModel`, `ShotsViewModel`, and `SettingsViewModel` so changing ceiling/half-life/threshold in Settings immediately updates the Home ring ratio, remaining math, and sleep-ready projection.

**Mandatory Phase 1 Tests:**
- `ShotDaoTest` / `ShotRepositoryTest`: verify insert, query, delete, `sourceName` + `isPlanned` round-trip persistence, and reactive `Flow` emission (no migration test needed for v1).
- `PreferencesRepositoryTest`: verify DataStore read/write round-trip and defaults (`400.0`, `5.0`, `50.0`) using a temporary test file/scope.
- Update `HomeViewModelTest` & `SettingsViewModelTest` to assert reactive updates when `ShotRepository` or `PreferencesRepository` emits new values.

**CHECKPOINT 1 GATE:**
- Run all `:applications:goswift:*:testDebugUnitTest`.
- Static check: confirm `GoSwiftDatabase` is still `version = 1`, `database/schemas/1.json` includes `sourceName` and `isPlanned`, and `HomeViewModel.kt` has zero mutable in-memory shot lists or hardcoded `400.0` limit constants bypassing `PreferencesRepository`.
- Check off `GSP-010`–`GSP-013` in `PUNCHLIST.md`.

---

### PHASE 2 — Eliminate Fake Data, Dead Screens & Stub Routes (P0)
**Tickets:** `GSP-020`, `GSP-021`, `GSP-022`, `GSP-023`, `GSP-024`, `GSP-025`, `GSP-026`
1. **GSP-020 & GSP-021 (`ShotsViewModel` / `ShotsUiRoute`):**
   - Remove fabricated empty-state doses (IDs 68/67/66). Render an honest empty state with a clear "Log caffeine" CTA.
   - Delete `10482 + shots.size`, `fidelityPercent`, and invented dose tags (`"HRV +4%"`, `"Cleared In-System"`, `"Glycemic Stable"`, mg-threshold-invented descriptions like `"AeroPress…"` / `"Sublingual drops"`). Render the real persisted `sourceName`, amount, timestamp, and engine-computed remaining contribution.
2. **GSP-022 (`InsightsUiRoute`):**
   - Replace all hardcoded strings/numbers (`"18d streak"`, `"91% sleep score"`, `"72 mg"`, weekly mock bars, `"CYP1A2 Fast"`, `"Fast CYP1A2 gene expression verified"`, fake export Toast) with a real `InsightsViewModel` fed by `ShotRepository` + `CaffeineDecayEngine` (real 7-day daily totals + 24h modeled curve) and permissioned `HealthRepository` (real Sleep/HR/HRV with explicit "Connect Health Connect" / "No data recorded" empty states).
3. **GSP-023 & GSP-024 (Navigation & Dead Code):**
   - Add `:applications:goswift:apps:mobile:features:input` to `apps/mobile/build.gradle.kts`.
   - Replace `StubRoute("Log")` in `goSwiftNavEntryProvider.kt` with `InputUiRoute` (hosting Caffeine / Water / Calories tabs, integrating `AddShotUiRoute` and `NutritionUiRoute`).
   - Audit `AddShotUiRoute.kt`, `AddShotViewModel.kt`, `CaffeineClock.kt`, `ShotItem.kt`: wire into shipped screens or delete completely if unused.
4. **GSP-025 (`SettingsUiRoute` / `SettingsViewModel`):**
   - Remove hardcoded `"Alex Rivera"`, `"MD-PhD Candidate"`, `"PRO METABOLIC TIER"`, `"99.4% Adherence"`, and `cacheSizeMb = 52.8`.
   - Gate `generateDebugData()` strictly behind `BuildConfig.DEBUG` (not visible or callable in release builds).
   - Remove no-op Toast buttons ("Export", "Calibrate") or implement real local JSON export / PK settings navigation.
5. **GSP-026 (`HomeUiRoute` / `HomeViewModel`):**
   - Replace static `"Next Window: in 38m"`, `"Metabolic Sync … 0m ago / 99.4% Fidelity"`, static corridor/half-life labels, and static ML insight paragraph with real engine outputs (`estimatedSleepReadyInstant`, `PharmacokineticConfig` values), real `HealthPermissionState` sync pill, or remove cards that have no real backing data.

**Mandatory Phase 2 Tests:**
- `ShotsViewModelTest`: assert empty repo emits `emptyList()` (zero fabricated doses) and displays exact `sourceName` from Room.
- `InsightsViewModelTest`: assert empty Room + denied Health Connect emits zero/empty states with zero fabricated metrics.
- `SettingsViewModelTest`: verify persisted slider/toggle updates and debug seeding gate.

**CHECKPOINT 2 GATE:**
- Run static grep audit across `applications/goswift/apps/`:
  - Must return **0 matches** for: `Alex Rivera`, `PRO METABOLIC`, `10482`, `52.8`, `StubRoute`, `CYP1A2`, `gene expression`, `99.4%`, `Zero-Crash Streak`.
- Verify every `GoSwiftDestination` in `goSwiftNavEntryProvider.kt` resolves to a real Composable route.
- Run full `:applications:goswift:*:testDebugUnitTest` + `:applications:goswift:apps:mobile:assembleDebug`.
- Check off `GSP-020`–`GSP-026` in `PUNCHLIST.md`.

---

### PHASE 3 — Health Connect Architecture & Round-Trip (P0/P1)
**Tickets:** `GSP-030`, `GSP-031`, `GSP-032`, `GSP-033`, `GSP-034`
1. **GSP-030 (Collapse Duplicate Contracts):**
   - Keep `data/.../health/HealthModels.kt` + pure-model `HealthRepository` returning `HealthDataResult<T>` and `Flow<HealthPermissionState>`.
   - Delete the duplicate raw-record `data/.../HealthRepository.kt` and obsolete impl.
   - Implement `HealthConnectRepositoryImpl` and bind it in `data/.../di/HealthModule.kt` (no empty comment files).
2. **GSP-031 (Layer Isolation):**
   - Refactor `HealthSyncViewModel` and `SettingsUiRoute` to consume `data.health.HealthRepository` exclusively.
   - Remove all direct `HealthConnectClient` read/query calls from `apps/mobile/features/`. Keep only `PermissionController.createRequestPermissionResultContract()` at the UI edge.
   - Feed the single shared `permissionState` flow to Home's sync status pill, HealthSync, Insights, and Settings.
3. **GSP-032 (30-Day Foreground Scope & Clamp Guard):**
   - Enforce automatic 30-day lookback clamping inside `HealthConnectRepositoryImpl` whenever historical permission is absent (`isClampedTo30Days = true`), catching `SecurityException` and mapping to `HealthDataResult.PermissionDenied`.
   - Record the v1 30-day foreground decision in `READINESS.md`.
4. **GSP-033 (Hydration & Nutrition Wiring):**
   - Connect `HomeViewModel` water logging and hydration display to `HydrationRepository` (with local fallback/cache if HC permission is not granted, cleanly surfaced in UI) instead of a disconnected local `Double`.
   - Verify `insertHydrationRecord` and `insertNutritionRecord` mapping and error handling via unit tests.
5. **GSP-034 (Alpha SDK Tracking):**
   - Document `connect-client 1.2.0-alpha06` tracking note and owner review checkpoint in `READINESS.md`.

**Mandatory Phase 3 Tests:**
- `HealthConnectRepositoryTest`: test `SdkUnavailable`, `PermissionDenied`, `SecurityException` recovery, missing metrics returning empty success, and 30-day lookback clamping setting `isClampedTo30Days = true`.
- `HydrationRepositoryTest` & `NutritionRepositoryTest`: verify read/write delegation and permission-denied handling.
- Update `HealthSyncViewModelTest` to test against a fake `HealthRepository`.

**CHECKPOINT 3 GATE:**
- Static grep audit: `androidx.health.connect.client` imports in `apps/mobile/features/` may ONLY reference `PermissionController` / permission contract launchers — zero `HealthConnectClient.getOrCreate`, `readRecords(`, or `insertRecords(` in UI/ViewModels.
- Verify every `android.permission.health.*` declared in `AndroidManifest.xml` corresponds directly to an active feature in code.
- Run `:applications:goswift:*:testDebugUnitTest` + `assembleDebug`.
- Check off `GSP-030`–`GSP-034` in `PUNCHLIST.md`.

---

### PHASE 4 — Bounded AI Advisory (P1)
**Tickets:** `GSP-040`
1. Wire `CaffeineAdvisoryAiService` into `ShotsViewModel` / `ShotsUiRoute` (Schedule tab):
   - Gate behind DataStore `aiAdvisoryEnabled` and `cloudAiConsentGranted`.
   - Build `SanitizedCaffeineTrendPayload` strictly from `CaffeineTelemetrySnapshot` + Room shot aggregates.
   - Render an explicit advisory card displaying either AI-generated text (only when enabled + consented + online) or clearly labeled `"Offline deterministic summary"` from `DeterministicAdvisoryFallback`, or hidden when disabled.
   - Remove any static `"AI Active"` pills from Home and Settings.

**Mandatory Phase 4 Tests:**
- `CaffeineAdvisoryAiServiceTest`:
  - `isAiEnabled = false` -> `AdvisorySummaryResult.DisabledByUser`.
  - `isAiEnabled = true`, `isCloudAiConsentGranted = false` -> local/fallback path, never calls cloud client.
  - Offline / quota exception -> `AdvisorySummaryResult.FallbackDeterministic`.
- **Privacy Wall Test (`AdvisoryPrivacyWallTest`):** Use Kotlin reflection on `SanitizedCaffeineTrendPayload::class.memberProperties` to assert zero properties reference any type in `com.zoewave.probase.goswift.data.health` or contain health-metric field names (`hrv`, `sleep`, `heartRate`, `steps`).

**CHECKPOINT 4 GATE:**
- Run `:applications:goswift:*:testDebugUnitTest`.
- Check off `GSP-040` in `PUNCHLIST.md`.

---

### PHASE 5 — Safety Copy, Disclaimer & Design System (P0/P1)
**Tickets:** `GSP-050`, `GSP-051`, `GSP-052`, `GSP-053`
1. **GSP-050 (Full String Audit):**
   - Scrub every string across `apps/mobile`, `apps/wear`, `data`, and `Docs/PlayStore/` so only transparent estimation language remains (`"Estimated caffeine remaining"`, `"Your configured daily limit"`). Zero bloodstream, serum, gene, diagnostic, or physician-report wording.
2. **GSP-051 (Disclaimer & Privacy Policy):**
   - Add an in-app non-medical disclaimer modal/banner on first launch (persisted via `disclaimerAccepted` in DataStore) and accessible from HealthSync & Settings.
   - Add a Privacy Policy link in Settings + HealthSync rationale screen pointing to the canonical hosted URL (and draft `Docs/PlayStore/PRIVACY_POLICY.md`).
3. **GSP-052 (Brand Fonts):**
   - Check if `Space Grotesk`, `Manrope`, and `JetBrains Mono` `.ttf` files exist in the repo or asset exports. If present, bundle in `apps/mobile/src/main/res/font/` and wire in `Type.kt` with `fontFeatureSettings = "tnum"`. If font binaries are unavailable in the repo, keep `tnum`, remove stale `"Replace with..."` TODO comments, and explicitly record the system-font decision in `READINESS.md`.
4. **GSP-053 (Large Text & Adaptive Layouts):**
   - Audit `HomeUiRoute`, `ShotsUiRoute`, `InsightsUiRoute`, `SettingsUiRoute`, and `GoSwiftMainScreen` for 200% font scaling (`Modifier.verticalScroll` where needed, wrapping flow rows, no fixed-height boxes clipping text).
   - Verify `GoSwiftMainScreen` uses `NavigationSuiteScaffold` + `currentWindowAdaptiveInfoV2()` cleanly and keeps Navigation 3 entry decorators ordered strictly as `rememberSaveableStateHolderNavEntryDecorator()` followed by `rememberViewModelStoreNavEntryDecorator()`.

**CHECKPOINT 5 GATE:**
- Static grep audit across entire `applications/goswift/` tree: 0 matches for `bloodstream`, `mg/dL`, `serum`, `CYP1A2`, `gene expression`, `Sleep Arch`, `physician report`.
- Run `:applications:goswift:*:testDebugUnitTest` + `assembleDebug`.
- Check off `GSP-050`–`GSP-053` in `PUNCHLIST.md`.

---

### PHASE 6 — Release Engineering (P0)
**Tickets:** `GSP-060`, `GSP-061`, `GSP-062`, `GSP-063`, `GSP-064`, `GSP-065`
1. **GSP-060:** Remove `:features:ai:model_pack` from `apps/mobile/build.gradle.kts` `assetPacks`. Build `assembleDebug` and record the exact new APK size in MB in `READINESS.md`.
2. **GSP-062:** Configure `apps/mobile/proguard-rules.pro` with verified keep rules for Hilt, Navigation 3 route keys (`@Serializable`), Kotlinx Serialization, Room 3 entities/DAOs, and Health Connect. Enable `isMinifyEnabled = true` and `isShrinkResources = true` in `release` buildType and verify `bundleRelease` compiles cleanly with zero R8 missing-class errors.
3. **GSP-063 & GSP-065:** Align `apps/wear/build.gradle.kts` `minSdk` to catalog `34`, set `versionName = "1.0.0"` on both mobile and wear, and ensure mobile and wear `versionCode` values follow Play companion conventions without colliding.
4. **GSP-064:** Delete unused `apps/mobile/google-services.json` (and record in `READINESS.md`).
5. **GSP-061:** Verify release builds compile cleanly; note owner Studio-signing step in `READINESS.md`.

**CHECKPOINT 6 GATE:**
```bash
./gradlew :applications:goswift:apps:mobile:assembleDebug \
          :applications:goswift:apps:mobile:bundleRelease \
          :applications:goswift:apps:wear:assembleDebug \
          :applications:goswift:apps:wear:bundleRelease
```
- Confirm `mobile-debug.apk` and `mobile-release.aab` sizes are lean (<50 MB without `model_pack`) and record sizes in `READINESS.md`.
- Check off `GSP-060`–`GSP-065` (leaving owner-device install checkbox noted for `GSP-061` if no physical device is attached).

---

### PHASE 7 — Store & Compliance Artifacts (P0)
**Tickets:** `GSP-070`, `GSP-071`, `GSP-072`, `GSP-073`
1. **GSP-070:** Create `Docs/PlayStore/HEALTH_CONNECT_DECLARATION.md` listing every exact `android.permission.health.*` in the merged mobile + wear manifests, the specific user-facing feature each permission powers, why no alternative exists, and a demo video script.
2. **GSP-071:** Create `Docs/PlayStore/DATA_SAFETY_ANSWERS.md` mapped directly to actual code (Room local-only storage, Health Connect reads/writes, zero Firebase, optional opt-in AI behavior).
3. **GSP-072:** Create `Docs/PlayStore/STORE_LISTING.md` (Title, Short Description <=80 chars, Full Description <=4000 chars, Category, Contact placeholders, Screenshot checklist) strictly scrubbed of clinical/diagnostic claims.
4. **GSP-073 (16 KB Page Size & Play Policy Sweep):** Verify 16 KB ELF alignment across any 64-bit `.so` libraries in the release AAB plus `targetSdk 37` compliance. Record findings in `READINESS.md`.

**CHECKPOINT 7 GATE:**
- Verify all markdown docs exist under `Docs/PlayStore/` and pass the clinical-copy grep check.
- Record 16 KB `.so` inspection results in `READINESS.md`.

---

### PHASE 8 — Wear OS v1 Parity (P1)
**Tickets:** `GSP-080`, `GSP-081`, `GSP-082`
1. **GSP-080:** Fix package/directory mismatches in `apps/wear/features/input/` (`AddShotViewModel.kt`, `HydrationViewModel.kt`) so package declarations match directory paths cleanly.
2. **GSP-081:** Add unit test suites for Wear Home and Wear Input ViewModels (`apps/wear/features/home/src/test/...` and `apps/wear/features/input/src/test/...`) covering shot logging, hydration/nutrition events, and error handling.
3. **GSP-082:** Record the explicit decision to defer Wear Tiles & Complications to v1.1 in `READINESS.md`.

**CHECKPOINT 8 GATE:**
```bash
./gradlew :applications:goswift:apps:wear:features:home:testDebugUnitTest \
          :applications:goswift:apps:wear:features:input:testDebugUnitTest \
          :applications:goswift:apps:wear:assembleDebug
```
- Zero compile errors, all Wear tests green. Check off `GSP-080`–`GSP-082` in `PUNCHLIST.md`.

---

### PHASE 9 — Quality Hardening & Full Test Coverage (P1)
**Tickets:** `GSP-090`, `GSP-091`, `GSP-092`, `GSP-093`, `GSP-094`, `GSP-095`
1. **GSP-090 (`DeterministicCaffeineDecayEngineTest` Full Matrix):**
   Expand unit tests to assert:
   - Exact decay at `0h`, `2.5h`, `5h`, `10h`.
   - `>10 half-lives` negligible cutoff and `negligibleCutoffMg` behavior (plus long half-life validation if configurable up to 24h).
   - Multi-dose superposition edge cases (overlapping doses, repeated identical timestamps).
   - `estimatedSleepReadyInstant` accuracy (above threshold, already below threshold).
   - DST spring-forward (`2026-03-08` `America/Los_Angeles`) and DST fall-back (`2026-11-01` `America/Los_Angeles`) transitions.
   - Cross-timezone travel (`UTC` -> `Asia/Tokyo`) ensuring UTC `Instant` decay stays invariant while local daily total boundaries shift accurately.
   - Planned-intake filtering (`includePlanned = false` vs `true`).
2. **GSP-091 (Repository, Fallback & Permission-Denied Coverage):**
   Confirm passing tests exist for `ShotRepository`/`ShotDao`, `PreferencesRepository`, `CaffeineAdvisoryAiService` fallbacks, `AdvisoryPrivacyWallTest`, and `HealthConnectRepositoryImpl` (`SdkUnavailable`, `PermissionDenied`, 30-day clamp).
3. **GSP-092 (Instrumented Smoke Test `androidTest/`):**
   Create `apps/mobile/src/androidTest/java/com/zoewave/probase/goswift/mobile/GoSwiftSmokeTest.kt` using Compose UI Test + HiltTestRunner (or ActivityScenario):
   - Note: if an older pre-GSP-013 debug APK is already installed on the emulator, uninstall `com.zoewave.probase.goswift` first so Room creates the fresh `version = 1` table cleanly.
   - Launches app -> accepts disclaimer -> logs a caffeine shot -> verifies Home ring updates -> recreates Activity / restarts state -> verifies shot persists in Room -> toggles theme in Settings -> verifies theme persists in DataStore -> navigates across all top-level destinations without crash.
   - Add Compose UI tests verifying 200% `LocalDensity(fontScale = 2.0f)` renders Home, Schedule, and Settings without exceptions, and compact vs. expanded width adapts `NavigationSuiteScaffold` to Navigation Rail.
4. **GSP-093:** Document crash-reporting v1 status (Play Vitals baseline vs. Firebase Crashlytics follow-up per GSP-064) in `READINESS.md`.
5. **GSP-094 (Performance Audit):**
   - Grep for any `blur(` or `RenderEffect.createBlurEffect` inside scrolling composables and remove if present.
   - Verify `evaluateSnapshot` is executed off the main UI composition path (inside ViewModel / `DefaultDispatcher`), never inside a Composable body.
6. **GSP-095 (Accessibility Audit):**
   - Ensure all interactive icon buttons meet `48.dp` minimum touch target (`Modifier.minimumInteractiveComponentSize()`).
   - Add descriptive `contentDescription` / `semantics(mergeDescendants = true)` to `CaffeineRemainingRing`, quick-log buttons, sliders, and navigation items.

**CHECKPOINT 9 GATE:**
```bash
./gradlew :applications:goswift:apps:mobile:testDebugUnitTest \
          :applications:goswift:apps:mobile:compileDebugAndroidTestKotlin
```
- Run every `:applications:goswift:*:testDebugUnitTest` across the entire tree (data, database, mobile features, wear features).
- If an emulator is available in Studio, run `adb uninstall com.zoewave.probase.goswift || true` then `./gradlew :applications:goswift:apps:mobile:connectedDebugAndroidTest` and record results.
- Check off `GSP-090`–`GSP-095` in `PUNCHLIST.md`.

---

### PHASE 10 — Documentation Reconciliation & Final E2E Sign-Off (P2)
**Tickets:** `GSP-100`, `GSP-101`
1. **GSP-100:** Reconcile `Docs/Dev/IMPLEMENTATION_PLAN.md`, `Docs/AGENT_BUILD_SPEC.md`, and `Docs/Dev/REVIEW_FEEDBACK_LOG.md` so they accurately describe the shipped modules, decisions, and scope (no phantom unbuilt features left undocumented).
2. **GSP-101:** Update `Docs/READINESS.md` (status table, test counts, APK/AAB size, R8 status, Wear alignment, dated evidence) and `Docs/PUNCHLIST.md`.
3. **Final Automated E2E Gate:** Execute `./scripts/test_goswift_e2e.sh` (or `--offline` if the sandbox blocks network) and resolve every `[FAIL]` until `FAIL : 0`.

**FINAL SIGN-OFF OUTPUT FORMAT:**
When all phases complete, produce a concise **Final Release Readiness Report** containing:
1. Table of every Gradle test task run + exact pass/fail counts.
2. Debug APK and Release AAB sizes (mobile + wear) and 16 KB `.so` alignment status.
3. Scoreboard output from `./scripts/test_goswift_e2e.sh` confirming `FAIL : 0`.
4. Exact remaining human-only actions required in Android Studio / Google Play Console (signing upload, submitting `HEALTH_CONNECT_DECLARATION.md` & `DATA_SAFETY_ANSWERS.md`, uploading `STORE_LISTING.md` assets).