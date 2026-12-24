# GoSwift Verification and Validation (V&V) Report

- **Last Updated:** 2026-12-23
- **Release Verified:** `0.1.0-alpha01` (Mobile `versionCode = 1001`, Wear OS `versionCode = 2001`)

## 1. Overview
Verification and validation of GoSwift are enforced through automated JUnit / Compose test suites across all data, mobile, and wearable modules together with the end-to-end compliance & binary audit script `./scripts/test_goswift_e2e.sh`.

## 2. Automated Test Suites (Verification)
* **Frameworks**: JUnit 4, Google Truth, MockK, `kotlinx-coroutines-test`, Jetpack Compose UI Test.
* **Executed Unit Test Suites (`testDebugUnitTest`)**:
  1. **Pharmacokinetics & Reference Math (`:applications:goswift:data`)**:
     * `DeterministicCaffeineDecayEngineTest`: `0h`, `2.5h`, `5h`, `10h`, `>10` half-lives cutoff, multi-dose superposition, closed-form sleep threshold projection, planned-vs-logged timeline continuity, DST fall-back & spring-forward transitions, cross-timezone invariance.
     * `ReferenceLimitCalculatorTest`: Adolescent (`16–17`, `100 mg` cap, `2.5 mg/kg`) vs. adult (`18+`, `400 mg` cap, `5.7 mg/kg`) reference scaling, hydration target clamping, profile boundary validation, Metric ↔ Imperial (`kg`/`lb`, `cm`/`ft`+`in`, `mL`/`fl oz`) conversions.
     * `CaffeineAdvisoryAiServiceTest`: `DisabledByUser` opt-out, within-limit & above-limit deterministic 7-day trend summaries, and reflection-based Privacy Wall assertion (`SanitizedCaffeineTrendPayload`).
  2. **Persistence & Health Connect Isolation (`:applications:goswift:data`)**:
     * `ShotRepositoryTest`: Entity mapping, planned dose metadata, single-record deletion, and `deleteAllShots()`.
     * `PreferencesRepositoryTest`: Real `PreferenceDataStoreFactory` persistence of PK settings, bounds clamping, `UserCalculatorProfile` nullable updates, and `ThemeRepositoryImpl` survival.
     * `HealthConnectRepositoryTest`: All 8 declared permissions, 30-day `resolveSafeWindow` clamping (`isClampedTo30Days = true`), `SdkUnavailable` fallback, and `SecurityException` → `PermissionDenied` mapping.
  3. **Mobile Feature ViewModels (`:apps:mobile:features:*`)**:
     * `HomeViewModelTest`: Initial state, `logIntake` decay update & `NutritionRepository` caffeine dual-write, and `dismissDisclaimer` persistence.
     * `ShotsViewModelTest`: Empty state honesty, Today vs. Earlier History grouping, deterministic advisory integration, `LogShot` dual-write, and `DeleteShot`.
     * `HealthSyncViewModelTest`: Disconnected defaults, authorized loading of Sleep (`total`, `DEEP`, `REM`), Heart Rate, HRV, and Daily Steps, plus `revokePermissions()`.
     * `SettingsViewModelTest`: Teenager reference limit suggestion & application, theme updates, PK slider rounding, RFC-8259 JSON export serialization, and `deleteAllLogs()`.
  4. **Wear OS Companion ViewModels (`:apps:wear:features:*`)**:
     * `WearHomeViewModelTest`: Shared `DeterministicCaffeineDecayEngine` evaluation and Health Connect sleep/steps/hydration/calorie aggregation.
     * `WearInputViewModelTest`: `AddShotViewModel.quickLogShot` dual-write & completion callback, `HydrationViewModel` caffeine-adjusted target & `quickLogWater`, and `NutritionViewModel` zero-calorie caffeine record filtering.
* **Instrumented & Compose UI Tests (`compileDebugAndroidTestKotlin` / `connectedDebugAndroidTest`)**:
  * `CalculatorProfileSectionTest`: Metric ↔ Imperial live conversion, age `17` → `100 mg / day` suggestion & `"Apply suggested limit"` state transition, and `< 16` validation error handling.
  * `GoSwiftSmokeTest`: Cold launch of `MainActivity` and adaptive navigation to `Settings` (`"HUMMINGBIRD FUEL"`).

## 3. End-to-End Release Gate (`./scripts/test_goswift_e2e.sh`)
The E2E validation pipeline verifies compiled debug & release artifacts across 8 audit sections:
1. **Preflight & Hygiene**: Module registration, absence of `model_pack` bloat, absence of stray `google-services.json`, non-colliding Mobile (`1001`) and Wear (`2001`) `versionCode`s.
2. **Gradle Compilation & Bundles**: Debug APKs, unit tests, `lintRelease`, and R8-minified release AABs for Mobile and Wear OS.
3. **Test Execution Audit**: Parses JUnit XML outputs to confirm every mandatory suite actually ran with `0` failures and `0` skipped tests.
4. **Merged Release Manifest Security**: Confirms `allowBackup="false"`, 8 foreground Health Connect permissions, absence of `READ_HEALTH_DATA_HISTORY` / `READ_HEALTH_DATA_IN_BACKGROUND` / `AD_ID` / `CAMERA` / `LOCATION`, and `START_VIEW_PERMISSION_USAGE`-protected `<activity-alias>`.
5. **Domain Honesty & Architecture**: Zero clinical/diagnostic terms (GSP-050), zero fabricated personas/counters/stubs (GSP-020..026), `BuildConfig.DEBUG` guard on seed generator (GSP-025), Room v1 schema export (`1.json`), Health Connect data-layer isolation (GSP-031), 30-day clamp (GSP-032), and AI Privacy Wall integrity (GSP-040).
6. **Compliance Docs & Live Policy Parity**: Verifies Play Store docs, HTTP 200 reachability of the wired Privacy Policy URL, and byte-for-byte parity against GitHub `main`.
7. **Release Lint Audit**: Confirms `0 Fatal` and `0 Error` in `lint-results-release.xml` with no `lint-baseline.xml`.
8. **Binary Size, 16 KB ELF Alignment & R8 Survival**: Verifies AAB/APK size thresholds, 16 KB page alignment (`p_align >= 0x4000`) for all bundled `.so` libraries (such as Room 3 `BundledSQLiteDriver`), and survival of `GoSwiftDestination` / `GoSwiftDatabase` in R8 `mapping.txt`.

## 4. Current Status
As of **December 23, 2026**, all unit test suites, AndroidTest compilations, release lint checks, R8 release bundles, and `./scripts/test_goswift_e2e.sh` audits pass with **`0 FAIL`** for Open Testing (`0.1.0-alpha01`).
