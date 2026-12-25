# GoSwift Production & Open Testing Punch List

- **Last Updated:** 2026-12-23
- **Release Target:** `0.1.0-alpha01` (Mobile `versionCode = 1001`, Wear OS `versionCode = 2001`)
- **Companion:** [`READINESS.md`](READINESS.md) (final audit & verification report)
- **Scope:** Everything in `applications/goswift` required for Google Play Open Testing (Alpha) across Mobile and Wear OS.

## Definition of Open Testing (Alpha) Ready
- [x] Release AABs & debug APKs build cleanly for both Mobile and Wear OS with R8 minification & resource shrinking enabled
- [x] Zero red or placeholder unit tests (`54` real assertions passing across `12` unit test suites + `2` AndroidTest UI suites compiling cleanly)
- [x] Zero fabricated physiological metrics, fake peripheral badges, placeholder profiles, stub tabs, or unreachable feature modules
- [x] Intake logs, theme mode, unit system, calculator profile, and PK parameters persist across process death (`Room` + `DataStore`)
- [x] Health Connect: all 8 foreground permissions declared & wired, 30-day rolling clamp enforced, permission rationale + revocation live, Play declaration & Data Safety docs aligned
- [x] Zero clinical or diagnostic claims in source code or Play Store documentation; dismissible first-launch General Wellness disclaimer & hosted Privacy Policy live
- [x] Coherent versioning (`0.1.0-alpha01`, Mobile `1001`, Wear `2001`) and 16 KB ELF page alignment verified

---

## Phase 0 — Green build and tests (P0)
- [x] **GSP-001 [P0|S] Rewrite `HomeViewModelTest` against the current ViewModel**
- [x] **GSP-002 [P0|S] Fix the stale steps assertion in `HealthSyncViewModelTest`**
- [x] **GSP-003 [P0|S] Fresh full Gradle build + full unit-test run across all 14 modules**
- [x] **GSP-004 [P0|S] Delete the orphan `insights/` feature dir**

## Phase 1 — Single source of truth + persistence (P0)
- [x] **GSP-010 [P0|M] Home ring reads Room (`ShotRepository`); eliminate ViewModel-local shot lists**
- [x] **GSP-011 [P0|M] Persist PK settings, hydration goal, theme mode, unit system, and calculator profile in Jetpack DataStore**
- [x] **GSP-012 [P0|M] Wire `PharmacokineticConfig` through `CaffeineDecayEngine` into Mobile (`Home`, `Shots`) and Wear (`Home`)**
- [x] **GSP-013 [P0|S] Persist shot source metadata + `deleteAllShots()` in Room v1**

## Phase 2 — Fake data, dead screens, stub routes (P0)
- [x] **GSP-020 [P0|S] Replace fabricated Shots empty state with clean zero-intake UX**
- [x] **GSP-021 [P0|S] Remove invented counters (`Serum Glucose`, `Circadian Index 88`, `Clear Toxins`, fake `Pixel Watch 2 / Whoop 4.0 / Dexcom G7` peripherals, fake `91%` sleep score)**
- [x] **GSP-022 [P0|S] Cut fake `Insights` tab**
- [x] **GSP-023 [P0|M] Wire unified 4th bottom-nav `Log` tab (`InputUiRoute`: Caffeine `AddShotUiRoute`, Water, Nutrition)**
- [x] **GSP-024 [P0|S] Wire `CaffeineClock` and `ShotItem` into `AddShotUiRoute` under `Log → Caffeine`**
- [x] **GSP-025 [P0|S] De-placeholder `SettingsUiRoute` identity & gate sample seed generator behind `BuildConfig.DEBUG`**
- [x] **GSP-026 [P0|M] Replace static Home copy with live PK countdown, real Health Connect status, and first-launch wellness disclaimer**

## Phase 3 — Health Connect, done right (P0/P1)
- [x] **GSP-030 [P0|M] Consolidate single `HealthConnectRepository` contract in `:applications:goswift:data`**
- [x] **GSP-031 [P1|M] Encapsulate all `HealthConnectClient` calls (`HealthConnectRepositoryImpl`, `HydrationRepositoryImpl`, `NutritionRepositoryImpl`) in data layer**
- [x] **GSP-032 [P0|S] Enforce foreground-only 30-day rolling clamp (`resolveSafeWindow`) without restricted history/background permissions**
- [x] **GSP-033 [P0|M] Fix local timezone offset (`ZoneId.systemDefault()`) and caffeine `NutritionRecord` dual-write across Mobile & Wear**
- [x] **GSP-034 [P1|S] Map `SleepSessionRecord.stages` (`DEEP`, `REM`, `LIGHT`, `AWAKE`) into `HealthSyncViewModel` and include all 8 permissions (`HydrationRecord` + `NutritionRecord` + `Sleep` + `Steps` + `HR` + `HRV`)**

## Phase 4 — AI advisory: ship honestly (P1)
- [x] **GSP-040 [P1|M] Enforce `SanitizedCaffeineContext` Privacy Wall and deterministic 7-day trend summary (`DeterministicAdvisoryFallback` with `Locale.US` formatting)**

## Phase 5 — Safety copy + design system (P0/P1)
- [x] **GSP-050 [P0|S] Scrub all clinical/diagnostic terms across Kotlin, XML, and Play Store docs**
- [x] **GSP-051 [P0|M] First-launch General Wellness disclaimer + live Privacy Policy hyperlink (`PrivacyPolicyLink`) in `HealthSync` and `Settings`**
- [x] **GSP-052 [P1|S] Clean `Type.kt` typography scale with tabular numerals (`tnum`) across data readouts**
- [x] **GSP-053 [P1|M] Adaptive edge-to-edge layout (`safeDrawingPadding()`) and full Light/Dark/System Material 3 theming across `SettingsUiRoute`**

## Phase 6 — Release engineering (P0)
- [x] **GSP-060 [P0|M] Strip unused ~153 MB `model_pack` asset bloat**
- [x] **GSP-061 [P0|S] Verify release AABs (`bundleRelease`) and debug APKs for both Mobile and Wear OS**
- [x] **GSP-062 [P0|M] Enable R8 `isMinifyEnabled = true` + `isShrinkResources = true` on both Mobile and Wear OS with Room 3 & Nav3 keep rules**
- [x] **GSP-063 [P0|S] Set coherent Open Testing versioning: `versionName = "0.1.0-alpha01"`, Mobile `versionCode = 1001`, Wear `versionCode = 2001`**
- [x] **GSP-064 [P0|S] Confirm zero unused `google-services.json` / ad / telemetry bloat**
- [x] **GSP-065 [P0|S] Harden Wear OS manifest (`allowBackup="false"`, `datastore/` backup exclusion, `READ_STEPS` alignment, `START_VIEW_PERMISSION_USAGE` guard on `<activity-alias>`)**

## Phase 7 — Store + compliance (P0)
- [x] **GSP-070 [P0|M] Finalize `HEALTH_CONNECT_DECLARATION.md` for all 8 foreground permissions**
- [x] **GSP-071 [P0|M] Finalize `DATA_SAFETY_ANSWERS.md` and `DATA_DELETION.md`**
- [x] **GSP-072 [P0|M] Finalize `STORE_LISTING.md` for Open Testing `v0.1.0-alpha01`**
- [x] **GSP-073 [P0|S] Verify target SDK 36, `lintRelease`, and 16 KB ELF page alignment across native `.so` libraries**

## Phase 8 — Wear OS v1 parity (P1)
- [x] **GSP-080 [P1|S] Align Wear OS packages and saveable Navigation 3 backstack**
- [x] **GSP-081 [P1|M] Replace Wear OS placeholder tests with real `WearHomeViewModelTest` and `WearInputViewModelTest` suites**
- [x] **GSP-082 [P1|S] Defer optional Wear Tiles/Complications to post-alpha (`v0.2`) while shipping full interactive Wear companion**

## Phase 9 — Quality & Alpha Open Testing Hardening (P0/P1)
- [x] **GSP-090 [P0|M] Fix `CaffeineDecayEngine` past/future `includePlanned` timeline continuity & config validation; expand `DeterministicCaffeineDecayEngineTest` (19 tests)**
- [x] **GSP-091 [P0|M] Replace all `assertThat(true)` stubs with real unit tests in `ShotRepositoryTest`, `PreferencesRepositoryTest`, `HealthConnectRepositoryTest`, and `SettingsViewModelTest`**
- [x] **GSP-092 [P1|M] Verify `GoSwiftSmokeTest` and `CalculatorProfileSectionTest` AndroidTest compilation**
- [x] **GSP-102 [P1|M] Build `CalculatorProfileSection` (Metric/Imperial unit toggle, Age/Weight/Height validation, `5.7 mg/kg/day` adult Reference Limit Calculator with one-tap Apply)**
- [x] **GSP-103 [P0|M] Unify Wear OS `HomeViewModel` onto `CaffeineDecayEngine` and fix `LogRoute` navigation-pop cancellation bug via `withContext(NonCancellable)` + post-write `onComplete`**
- [x] **GSP-104 [P1|M] Add RFC-8259 JSON log export (`ACTION_SEND`) and `"Delete All Local Logs"` confirmation dialog to `SettingsUiRoute`**

## Phase 10 — Documentation & Final Sign-Off (P0)
- [x] **GSP-100 [P0|S] Update all Architecture, Requirements, Regulatory, QA, and Play Store docs to `2026-12-23` (`v0.1.0-alpha01`)**
- [x] **GSP-101 [P0|S] Execute full `./scripts/test_goswift_e2e.sh` gate (`0 FAIL`) and record metrics in `READINESS.md`**
