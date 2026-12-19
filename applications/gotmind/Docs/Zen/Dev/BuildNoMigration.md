# TASK: Integrate Mental Wellness (GotMeditation) into GotMind (`ProBase`)

You are integrating the standalone reference app **GotMeditation** (`https://github.com/developerY/GotMeditation`, or local staging copy if already present) into the **GotMind** multi-module app inside `ProBase` (`applications/gotmind/`).

Follow EVERY rule, phase, and checkpoint in exact order. Do NOT skip steps. Do NOT guess APIs—read existing GotMind modules first and match their exact patterns. You are NOT done until `./scripts/test_gotmind_e2e.sh` runs to completion with **0 FAIL**.

---

## HARD RED LINES (VIOLATING ANY OF THESE = FAILURE)

1. **Strict Scope:** ONLY create or edit files under:
   - `applications/gotmind/**`
   - `settings.gradle.kts` (ONLY to register the new `:applications:gotmind:features:meditation` module)
   - `scripts/test_gotmind_e2e.sh`
   - **NEVER** modify sibling apps (`applications/ashbike`, `kocolor`, `seaweed`, `photodo`, `goswift`), `features/xr/`, `build-logic/`, `core/`, or `gradle/libs.versions.toml` (every dependency you need is already in `gradle/libs.versions.toml`).
2. **Do NOT Copy Junk from `GotMeditation`:** NEVER copy or commit:
   - `com.example.*` package names (refactor ALL code to `com.zoewave.probase.gotmind.*`)
   - `MainActivity.kt`, standalone `AndroidManifest.xml` `<application>`/`<activity>` tags, `app/build.gradle.kts`, `proguard-rules.pro`, `signingConfigs`, `.env*`, `metadata.json`, `design/*.html`, `gradlew`, `gradle/`, or `ic_launcher*` icons
   - `ExampleUnitTest.kt`, `ExampleRobolectricTest.kt`, `ExampleInstrumentedTest.kt` (E2E script forbids `*Example*Test*`)
3. **Match ProBase Stack Exactly (from `gradle/libs.versions.toml`):**
   - **Navigation 3 ONLY** (`androidx-navigation3-runtime`, `androidx-navigation3-ui`, `GotMindRoute` / `NavKey`). **DO NOT** use Navigation 2 (`androidx.navigation.compose` / `NavHost`).
   - **Room 3 ONLY** (`libs.room.runtime`, `libs.room.compiler`, `libs.sqlite.bundled` — `androidx.room3`). **DO NOT** use Room 2 (`androidx.room.*`).
   - **Hilt ONLY** (`@HiltViewModel`, `@Inject`, `@Module`, `@InstallIn`). Match existing GotMind convention plugins (`composetemplate.android.library`, `composetemplate.android.library.compose`, `composetemplate.android.hilt`, `alias(libs.plugins.ksp)`).
   - **Pre-Launch Room Policy (NO Migrations):** The app is not live yet. Keep `GotMindDatabase` at **`version = 1`** and add the meditation entities/DAOs directly in place. **DO NOT** bump the DB version, **DO NOT** write any `Migration` classes, **DO NOT** add `fallbackToDestructiveMigration()`, and **DO NOT** set `exportSchema = false`. Regenerate/overwrite the `1.json` Room schema export cleanly.
   - **No New Permissions & No Network/AI Calls:** Stay 100% local-first. Do NOT add `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `RECORD_AUDIO`, `AD_ID`, `AdServices`, `CAMERA`, `LOCATION`, `STORAGE`, `AICore`, or Gemini API calls. Keep `ZenAudioEngine` audio playback lifecycle-scoped to the app/ViewModel (`onCleared()` and lifecycle stop/pause cleanup).
   - **Theme & Light/Dark Mode Compliance:** NEVER hardcode `Color(0xFF0F0F0F)`, `Color(0xFF1E1E1E)`, or wrap screens in a standalone `GotMindTheme` that ignores the user's Light/Dark theme setting. Use `MaterialTheme.colorScheme` (or theme-aware tokens derived from GotMind's theme).
   - **Zero Leftovers:** ZERO `Log.d(...)`, `println(...)`, `// TODO`, `// FIXME` in production Kotlin sources. ZERO `@Ignore` annotations in tests. ZERO `lint-baseline.xml` or `abortOnError = false`. ZERO raw API keys.
   - **Never Weaken E2E Checks:** When updating `scripts/test_gotmind_e2e.sh`, ONLY add checks for Meditation/Mental Wellness. NEVER delete, comment out, or downgrade existing assertions.

---

## PHASE 0 — READ-ONLY DISCOVERY (STOP & PRINT PLAN BEFORE EDITING)

Before modifying a single file, read and inspect:
1. Reference source (`GotMeditation`): `ZenModels.kt`, `ZenCatalog.kt`, `ZenDatabase.kt`, `ZenPreferencesRepository.kt`, `ZenRepository.kt`, `ZenAudioEngine.kt`, `ZenViewModel.kt`, `ZenChrome.kt`, `GotMindApp.kt`, and all 7 screens:
   - `ZenHomeScreen.kt`
   - `GuidedMeditationScreen.kt`
   - `BreathingExercisesScreen.kt`
   - `MindfulnessExercisesScreen.kt`
   - `SoundscapesScreen.kt`
   - `QuietTimeScreen.kt`
   - `PersonalZenProgressScreen.kt`
2. Existing GotMind modules to mirror their exact conventions:
   - `applications/gotmind/apps/mobile/build.gradle.kts` and Nav3 routing (`GotMindRoute` / adaptive navigation bar/rail)
   - `applications/gotmind/features/memblox/build.gradle.kts` (copy its exact plugin/dependency pattern for the new feature module)
   - `applications/gotmind/model/**`
   - `applications/gotmind/database/**` (`GotMindDatabase`, entities, DAOs, schema export path, DI module)
   - `applications/gotmind/data/**` (`AppSettingsRepository` DataStore + `runCatching` enum parsing pattern)
   - `applications/gotmind/analytics/**` (`FirebaseAnalyticsHelper`)
   - `applications/gotmind/Docs/**` (`Privacy_Policy.md`, `Data_Deletion_Instructions.md`, `PlayStore.md`, `PlayStore/Release/Release.md`)
   - `scripts/test_gotmind_e2e.sh`

**CHECKPOINT 0:** Output a concise file-by-file integration plan listing every file you will create or modify. Do not start coding until you have verified all existing package names, DI bindings, and convention plugin IDs.

---

## PHASE 1 — MODEL, ROOM 3 DATABASE & DATA LAYER

Integrate the non-UI layers cleanly into existing GotMind modules:

1. **`:applications:gotmind:model`**
   - Port `ZenModels.kt` to package `com.zoewave.probase.gotmind.model` (or `.model.meditation`).
   - Ensure all models/enums are clean Kotlin types with no Android UI dependencies and `@Serializable` where needed.
2. **`:applications:gotmind:database`**
   - Port the Room entities and DAOs from `ZenDatabase.kt` into `applications/gotmind/database` using **Room 3** (`androidx.room3.*`).
   - Add the new entities and DAO accessors directly to `GotMindDatabase` while **keeping `version = 1`** (no `Migration`, no `fallbackToDestructiveMigration()`, no second standalone database).
   - Keep `exportSchema = true` and verify the exported `1.json` schema updates cleanly on build.
   - Provide the new DAO(s) via the existing Hilt database module.
3. **`:applications:gotmind:data`**
   - Port `ZenCatalog.kt`, `ZenRepository.kt`, and `ZenPreferencesRepository.kt` into `com.zoewave.probase.gotmind.data.*`.
   - Wire with Hilt (`@Inject constructor(...)` / `@Singleton` / `@Binds` or `@Provides` matching `AppSettingsRepository`).
   - **Critical Hardening:** Wrap EVERY enum `.valueOf(...)` parse in `ZenPreferencesRepository` inside `runCatching { ... }.getOrDefault(...)` so corrupt DataStore values never crash the app.

**CHECKPOINT 1 — VERIFY BEFORE MOVING ON:**
Run:
```bash
./gradlew :applications:gotmind:model:testDebugUnitTest \
          :applications:gotmind:database:testDebugUnitTest \
          :applications:gotmind:data:testDebugUnitTest
```
All three must compile and pass with 0 errors.

---

## PHASE 2 — FEATURE MODULE, AUDIO ENGINE, UI & NAV3 WIRING

1. **Create `:applications:gotmind:features:meditation`** (unless a meditation/wellness module already exists under `applications/gotmind/features/`—if so, use it):
   - Register `:applications:gotmind:features:meditation` in `settings.gradle.kts`.
   - Create `build.gradle.kts` mirroring `applications/gotmind/features/memblox/build.gradle.kts` (using ProBase convention plugins, `namespace = "com.zoewave.probase.gotmind.features.meditation"`, and `libs.*` aliases only).
   - Add `implementation(project(":applications:gotmind:features:meditation"))` to `applications/gotmind/apps/mobile/build.gradle.kts`.
2. **Port `ZenAudioEngine.kt`:**
   - Place in `com.zoewave.probase.gotmind.features.meditation.audio` (Hilt-injectable or cleanly owned by `ZenViewModel` with an interface for unit testing).
   - Guarantee all `AudioTrack` / audio jobs stop and release cleanly on pause, stop, screen exit, and `ViewModel.onCleared()` so audio never leaks in the background.
   - Zero new manifest permissions.
3. **Port `ZenViewModel.kt`:**
   - Convert to `@HiltViewModel` with `@Inject constructor(...)` injecting `ZenRepository`, `ZenPreferencesRepository`, `ZenAudioEngine` (via interface for testability), and GotMind's analytics helper (`FirebaseAnalyticsHelper` / analytics interface) to log anonymized meditation session start/completion events (no PII).
   - Remove any `AndroidViewModel` / manual `ViewModelProvider.Factory` boilerplate from the standalone repo.
4. **Port UI, Fonts & Resources:**
   - Port `ZenChrome.kt` and all 7 screens (`ZenHomeScreen`, `GuidedMeditationScreen`, `BreathingExercisesScreen`, `MindfulnessExercisesScreen`, `SoundscapesScreen`, `QuietTimeScreen`, `PersonalZenProgressScreen`).
   - Adapt all colors/surfaces to respect GotMind's Light & Dark `MaterialTheme.colorScheme` (NO hardcoded `Color(0xFF0F0F0F)` or `Color(0xFF1E1E1E)`).
   - Namespace all string keys with `meditation_` or `zen_` in `features/meditation/src/main/res/values/strings.xml` so there are zero duplicate resource collisions.
   - Move `commissioner.ttf`, `fragment_mono.ttf`, `fraunces.ttf` (and any non-launcher artwork renamed cleanly, e.g., `img_meditation_zen_hero.jpg`) into `features/meditation/src/main/res/`.
5. **Wire Navigation 3 in `:applications:gotmind:apps:mobile`:**
   - Add `@Serializable` Navigation 3 routes for Meditation / Mental Wellness (home + sub-screens: Guided Meditation, Breathing, Mindfulness, Soundscapes, Quiet Time, Personal Zen Progress) into GotMind's existing `GotMindRoute` / `NavKey` hierarchy.
   - Expose Mental Wellness / Meditation clearly from GotMind's adaptive top-level navigation (`NavigationSuiteScaffold` / bottom bar / rail) or Games/Wellness hub so it works seamlessly on phones and large screens.
   - Ensure `proguard-rules.pro` preserves any new `@Serializable` Nav3 route classes if needed for R8.
   - Bump `versionCode` by +1 (e.g., `7` -> `8`) and `versionName` patch by +1 (e.g., `"0.0.7"` -> `"0.0.8"`) in `applications/gotmind/apps/mobile/build.gradle.kts`.

**CHECKPOINT 2 — VERIFY BEFORE MOVING ON:**
Run:
```bash
./gradlew :applications:gotmind:apps:mobile:processReleaseMainManifest \
          :applications:gotmind:apps:mobile:assembleDebug \
          :applications:gotmind:apps:mobile:lintRelease
```
Verify:
- Build succeeds with 0 errors.
- `lintRelease` has **0 Fatal, 0 Error**.
- Merged release manifest contains ZERO newly added permissions (no `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `RECORD_AUDIO`, `AD_ID`, etc.).

---

## PHASE 3 — MANDATORY AUTOMATED TESTS (ZERO `@Ignore`, ZERO PLACEHOLDERS)

Write real, meaningful tests using libraries already in `libs.versions.toml` (`junit`, `truth`, `mockk`, `kotlinx-coroutines-test`, `turbine`, `robolectric` if needed):

1. **`ZenCatalog` & `ZenAudioEngine` Unit Tests** (`features/meditation/src/test/...`):
   - `ZenCatalogTest`: verify guided sessions, breathing patterns, mindfulness exercises, and soundscape presets are non-empty, have unique IDs, and valid positive durations.
   - `ZenAudioEngineTest`: verify state transitions (start/stop/mix layers/volume bounds/cleanup/release) without crashing on JVM (abstract/mock Android `AudioTrack` cleanly).
2. **`ZenViewModelTest`** (`features/meditation/src/test/...`):
   - Verify initial state, starting/pausing/completing a Guided Meditation, Breathing, Quiet Time, and Soundscape session, logging session completion to `ZenRepository`, updating streaks/progress, and releasing audio in `onCleared()`.
3. **`ZenPreferencesRepositoryTest`** (`data/src/test/...`):
   - Verify saving/reading preferences AND verify that corrupted/unknown enum strings in DataStore safely fall back to defaults without throwing.
4. **`ZenRepositoryTest` & `GotMindDatabaseTest`** (`data/src/test/...` and `database/src/test/...`):
   - Verify inserting, querying, and aggregating meditation sessions and streaks alongside existing Hall of Fame game scores in `GotMindDatabase` (`version = 1`).
5. **Instrumented Smoke Test** (`apps/mobile/src/androidTest/...`):
   - Add/extend Compose + Nav3 UI test verifying the user can navigate to Mental Wellness / Meditation and reach the core meditation sub-screens without crashing.

**CHECKPOINT 3 — VERIFY BEFORE MOVING ON:**
Run:
```bash
./gradlew :applications:gotmind:features:meditation:testDebugUnitTest \
          :applications:gotmind:data:testDebugUnitTest \
          :applications:gotmind:database:testDebugUnitTest \
          :applications:gotmind:model:testDebugUnitTest \
          :applications:gotmind:apps:mobile:testDebugUnitTest \
          :applications:gotmind:apps:mobile:assembleDebugAndroidTest
```
Every suite must execute and pass with 0 failures, 0 errors, and 0 skipped tests.

---

## PHASE 4 — DOCS & PLAY STORE PARITY

Update the documentation under `applications/gotmind/Docs/` so it accurately reflects all three pillars (**MemBlox**, **SoundMind / MindWave**, and **Mental Wellness / Meditation**):
1. `Privacy_Policy.md`: Mention Mental Wellness / Meditation (guided meditations, breathing exercises, mindfulness, soundscapes, quiet time, personal progress), confirm 100% local-first session/progress storage, confirm wellness-only / no medical claims, keep Firebase Crashlytics (90 days) & Analytics (2–14 months) + Settings > About deletion workflow intact.
2. `Data_Deletion_Instructions.md`: Include meditation history/preferences under Local Data deleted upon uninstall/clear storage.
3. `PlayStore.md`: Add Mental Wellness / Meditation feature copy covering Guided Meditation, Breathing Exercises, Mindfulness, Soundscapes, Quiet Time, and Personal Zen Progress (without making medical claims).
4. `Docs/PlayStore/Release/Release.md`: Add the new release entry for the bumped `versionCode` / `versionName`.

---

## PHASE 5 — UPDATE `scripts/test_gotmind_e2e.sh`

Surgically update `scripts/test_gotmind_e2e.sh` while preserving ALL existing checks intact:

1. **Section 2 (`MODULE_DIRS`):** Add `"${GOTMIND_DIR}/features/meditation"` so its `testDebugUnitTest` runs automatically and its stale JUnit XMLs are cleared before each run.
2. **Section 3 (Mandatory GotMind Unit Test Suites):** Add mandatory suite assertions for:
   - `"ZenViewModel|MeditationViewModel|Meditation / Zen ViewModel Unit Tests"`
   - `"ZenAudioEngine|ZenCatalog|Meditation Audio / Catalog Unit Tests"`
   - `"ZenRepository|ZenPreferencesRepository|Meditation Repository / Preferences Unit Tests"`
3. **Section 5B (DataStore Enum Parsing Hardening):** Extend the bare `.valueOf(` check to scan BOTH `*AppSettingsRepository*.kt` AND `*ZenPreferencesRepository*.kt` under `${GOTMIND_DIR}/data`.
4. **Section 6 (Store Copy & Privacy Policy Parity):**
   - Update the `PlayStore.md` check so it verifies **MemBlox**, **SoundMind/MindWave**, AND **Meditation/Zen** are all present.
   - Verify `Privacy_Policy.md` mentions Meditation/Wellness alongside Crashlytics and Analytics.
5. **Section 8 (R8 Symbol Survival):**
   - Extend `CORE_R8_HITS` (or add a dedicated Meditation R8 check) to verify `ZenViewModel`, `ZenAudioEngine`, and `ZenRepository` (or equivalent ported class names) exist in release `mapping.txt`.
   - Confirm Meditation Nav3 route symbols are present in `seeds.txt` / `mapping.txt`.
6. **Section 11 (Human-Only Sign-Offs):**
   - Update the Play Store Assets & Signed Release Device Smoke Test manual checklists to include Mental Wellness / Meditation (all 7 screens, audio synthesis start/stop, progress persistence across restart, Light/Dark theme, fresh install/clear-data on dev devices for v1 schema update, and Play Console **Health apps** wellness/no-medical-claims declaration).

---

## PHASE 6 — FINAL VERIFICATION GATE (MANDATORY BEFORE FINISHING)

Run the full End-to-End Verification Suite from the repo root:
```bash
./scripts/test_gotmind_e2e.sh
```
*(If your environment has no outbound internet for the GitHub Privacy Policy check, run `./scripts/test_gotmind_e2e.sh --offline` and explicitly state that you ran `--offline`.)*

### Required Exit Criteria:
- `FAIL   : 0`
- All existing 31+ unit tests AND all new Meditation unit tests PASS (0 failed, 0 errors, 0 skipped).
- `lintRelease`: 0 Fatal, 0 Error.
- `bundleRelease`: R8 enabled (`mapping.txt` generated, `proguard_map=True`, `baseline.prof` bundled, 16 KB ELF alignment PASSED).
- Merged manifest: `minSdk=34`, `targetSdk=37`, zero leaked/banned permissions, zero `POST_NOTIFICATIONS`.
- `GotMindDatabase` remains at `version = 1` with `exportSchema = true`, updated `1.json`, and zero `fallbackToDestructiveMigration()` calls.
- `git status`: ZERO edits outside `applications/gotmind/**`, `settings.gradle.kts`, and `scripts/test_gotmind_e2e.sh`.

### Final Report Format:
When done, output ONLY:
1. The exact `FINAL END-TO-END SCOREBOARD` from `./scripts/test_gotmind_e2e.sh`.
2. Complete list of created/modified files (`git status --short`).
3. Confirmation that `GotMindDatabase` stayed at `version = 1` (with updated `1.json` schema and zero migrations / zero `fallbackToDestructiveMigration()`) and the new `versionCode` / `versionName`.
4. Any warnings (`WARN`) remaining and why they are safe (or confirm you fixed them).