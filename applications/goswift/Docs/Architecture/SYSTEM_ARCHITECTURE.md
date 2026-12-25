# GoSwift System Architecture (SDS)

- **Last Updated:** 2026-12-23
- **Release Target:** `0.1.0-alpha01` (Mobile `versionCode = 1001`, Wear OS `versionCode = 2001`)

## 1. Overview
GoSwift is a local-first, privacy-focused caffeine, hydration, and general wellness pacing application consisting of an Android smartphone/tablet/foldable application and a Wear OS companion application. It adheres to Modern Android Development (MAD) standards using Jetpack Compose, Material 3, Jetpack Navigation 3, Kotlin Coroutines/Flow, Hilt (KSP), Jetpack DataStore, and Room 3 (`androidx.room3` with `BundledSQLiteDriver`).

## 2. Module Topology (`applications/goswift`)
GoSwift is structured into 14 Gradle subprojects to enforce clean architectural boundaries and parallel build execution:

* **Shared Core Modules**
  * `:applications:goswift:model`: Pure Kotlin domain models (`CaffeineShot`) with zero Android framework dependencies.
  * `:applications:goswift:database`: Room 3 (`androidx.room3`) SQLite persistence (`GoSwiftDatabase` v2 with an automatic v1 → v2 migration, exported schemas `schemas/.../1.json` and `2.json`, `ShotEntity`, `WaterLogEntity`, `MealLogEntity`, `ShotDao` with `getAllShots`, `insertShot`, `deleteShot`, `deleteAllShots`).
  * `:applications:goswift:data`: Centralized repository and domain math layer:
    * `caffeine/`: `DeterministicCaffeineDecayEngine`, `PharmacokineticConfig`, `ReferenceLimitCalculator`, `UserCalculatorProfile`, `BodyMeasurementConverter`, and `CaffeineAdvisoryAiService` (`DeterministicAdvisoryFallback` + `SanitizedCaffeineTrendPayload`).
    * `health/`: `HealthRepository` & `HealthConnectRepositoryImpl` (8 declared Health Connect permissions, 30-day foreground clamp, sleep stage aggregation).
    * `PreferencesRepositoryImpl` & `ThemeRepositoryImpl` (Jetpack DataStore persistence), `ShotRepositoryImpl`, `HydrationRepositoryImpl`, and `NutritionRepositoryImpl` (with local timezone offset resolution and caffeine `NutritionRecord` dual-write).
  * `:applications:goswift:features:main`: Shared `@Serializable` Jetpack Navigation 3 route keys (`GoSwiftDestination`: `Home`, `Schedule`, `Log`, `HealthSync`, `Settings`).

* **Mobile Application (`:applications:goswift:apps:mobile`)**
  * Host shell wiring `MainActivity` (including Health Connect rationale intent routing), `GoSwiftTheme` (Light/Dark/System Material 3 schemes and `tnum` tabular numerals), and `GoSwiftMainScreen` (`NavigationSuiteScaffold` + `NavDisplay` with `rememberSaveable` backstack and ordered `rememberSaveableStateHolderNavEntryDecorator` → `rememberViewModelStoreNavEntryDecorator`).
  * `:apps:mobile:features:home`: Live Fuel Dashboard with multi-segment `CaffeineRemainingRing`, transparent `"Estimated caffeine remaining"` readout, sleep-ready clearance projection, quick caffeine & water logging, Health Connect context cards, and dismissible first-launch General Wellness Disclaimer banner.
  * `:apps:mobile:features:shots`: Schedule & Intake History screen with 24-hour clearance sparkline (logged vs. planned), on-device 7-day trend advisory card, custom/planned dose dialog, per-entry deletion, and Today / Yesterday / Earlier History grouping; also provides `AddShotUiRoute` (`CaffeineClock` + presets + custom input).
  * `:apps:mobile:features:input`: Unified `Log` tab container combining **Caffeine** (`AddShotUiRoute`), **Hydration** (`WaterLogRoute`), and **Nutrition** (`NutritionUiRoute`).
  * `:apps:mobile:features:nutrition`: Daily meal calorie logger stored in Room, with an optional Health Connect `NutritionRecord` copy (filtering zero-calorie caffeine dual-writes from meal lists).
  * `:apps:mobile:features:healthsync`: Real-time Health Connect permission onboarding, partial/full authorization state, sleep duration & Deep/REM stages, Heart Rate & HRV, daily steps, write-back status, permission revocation, and Privacy Policy link.
  * `:apps:mobile:features:settings`: Theme selector (`System`/`Dark`/`Light`), `CalculatorProfileSection` (Metric/Imperial age/weight/height reference calculator), PK sliders (Daily Limit `50–600 mg`, Half-Life `2.0–10.0 h`, Sleep Threshold `15–100 mg`, Hydration Goal `1500–4000 mL`), Microdose Quantum selector, Health Connect permission manager, JSON log export (`ACTION_SEND`), `"Delete All Local Logs"` confirmation dialog, `BuildConfig.DEBUG`-gated seed generator, and Non-Medical General Wellness disclosure.

* **Wear OS Companion (`:applications:goswift:apps:wear`)**
  * Host shell using `androidx.wear.compose.material3` (`AppScaffold`), `androidx.wear.compose.navigation3` (`SwipeDismissableSceneStrategy`), and saveable `NavDisplay` backstack.
  * `:apps:wear:features:home`: Glanceable wrist dashboard powered by `DeterministicCaffeineDecayEngine` and `PreferencesRepository`, displaying estimated remaining caffeine, daily intake vs. limit, sleep-ready time, water intake vs. goal, sleep duration, steps, and calories.
  * `:apps:wear:features:input`: `NonCancellable` quick-log actions for Caffeine (`20 / 40 / 80 mg` with Health Connect dual-write), Water (`250 / 500 mL`), and Meals (`200 / 500 kcal`).

## 3. Data Flow & State Management
GoSwift enforces Unidirectional Data Flow (UDF):
1. **UI Layer**: Stateless Compose screens render `StateFlow<UiState>` collected via `collectAsStateWithLifecycle()` and emit user intents/callbacks to Hilt `@HiltViewModel` instances.
2. **Single Source of Truth**: All caffeine records flow reactively from Room 3 (`ShotRepository.getAllShots()`), and all user parameters flow from Jetpack DataStore (`PreferencesRepository`).
3. **Deterministic Domain Evaluation**: Both Mobile and Wear OS compute decay snapshots exclusively through `CaffeineDecayEngine`, ensuring identical clearance math across form factors.
4. **Watch → Phone Log Sync (`data/sync`)**: The watch saves caffeine, water, and meal logs in its own Room database, then queues each one as a Data Layer item at `/goswift/log/{id}`. Play services holds items while the devices are apart. On the phone, `WatchLogListenerService` (and a catch-up pass whenever the app opens) saves the log under the same id, copies it to Health Connect when permitted, and deletes the item. 
5. **Phone → Watch Mirror (`data/sync`)**: `PhoneSnapshotPublisher` keeps one Data Layer item at `/goswift/state` with recent logs (7 days of caffeine, 2 days of water and meals) and the four settings the watch uses. `PhoneSnapshotReceiver` on the watch mirrors it when it arrives and when the watch app opens. The phone wins: settings are overwritten, and a log the phone listed before but no longer lists is removed. Watch logs the phone has not listed yet are kept. Health Connect data and the body profile are never included.

## 4. Bounded Advisory & Privacy Wall
* **Strict Isolation**: Health Connect records (`data/health`) and `UserCalculatorProfile` measurements are never passed into `CaffeineAdvisoryAiService`.
* **Deterministic On-Device Summary**: In `v0.1.0-alpha01`, `DeterministicAdvisoryFallback` is bound as the production `CaffeineAdvisoryAiService`, generating instant, 100% offline 7-day pacing summaries without network dependencies or LLM hallucination risk.

## 5. Security & Backup Hardening
* Both Mobile and Wear OS manifests enforce `android:allowBackup="false"`, `data_extraction_rules.xml`, and `backup_rules.xml` excluding `database`, `sharedpref`, and `datastore/` files from cloud backup and device transfer.
* Both Mobile and Wear OS release builds enable R8 shrinking, obfuscation, and resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) with Room 3 and Navigation 3 keep rules.
