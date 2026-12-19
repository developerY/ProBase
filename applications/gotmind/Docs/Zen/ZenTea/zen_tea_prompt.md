**Yes—completed Tea Rituals should log into Personal Zen Progress.**

Here is why it makes both product and architectural sense:

* **Cohesive Zen pillar:** Tea Ceremonies are a core mindfulness ritual inside the **ZEN** hub, so counting completed sessions and minutes toward daily streaks and Personal Zen Progress keeps the entire Zen experience unified rather than siloed.
* **Zero Room schema changes:** `GotMindDatabase` already has `SessionRecordEntity` at `version = 1` and `zen-tea.zip` has no database of its own, so logging completed tea rituals reuses the existing table with no migration needed.


* **Clean module boundary:** Because `CalmRepository` currently lives in `:applications:gotmind:features:calm` while `GotMindDatabase` and its DAOs live in `:applications:gotmind:database`, `:features:tea` should **not** depend on `:features:calm`. Instead, put a lightweight shared session-logging repository in `:applications:gotmind:data` backed by the existing `SessionRecordDao` so both `:features:calm` and `:features:tea` write to the same table and `PersonalZenProgressScreen` reflects completed tea rituals automatically.

---

### Strict, Checkpointed Coding-Agent Prompt (Option A: `:applications:gotmind:features:tea`)

Copy and paste the block below directly into your coding agent (with `zen-tea.zip` extracted or accessible in your workspace):

```markdown
# TASK: Integrate Zen Tea (`zen-tea.zip`) into GotMind (`ProBase`) — Option A (`:features:tea`)

You are integrating the standalone reference app **Zen Tea** (`zen-tea.zip`) into the **GotMind** multi-module app inside `ProBase` (`applications/gotmind/`) as a new isolated feature module `:applications:gotmind:features:tea`, accessible from the **ZEN** pillar (`ZenHomeScreen`) and logging completed rituals into **Personal Zen Progress**.

Follow EVERY rule, phase, and checkpoint in exact order. Do NOT skip steps. Do NOT guess APIs—read existing GotMind modules first and mirror their exact patterns. You are NOT done until `./scripts/test_gotmind_e2e.sh` runs to completion (WITHOUT `--fast`) with **0 FAIL**.

---

## HARD RED LINES (VIOLATING ANY OF THESE = FAILURE)

1. **Strict Scope:** ONLY create or edit files under:
   - `applications/gotmind/**`
   - `settings.gradle.kts` (ONLY to register `:applications:gotmind:features:tea`)
   - `scripts/test_gotmind_e2e.sh`
   - **NEVER** modify sibling apps (`applications/ashbike`, `kocolor`, `seaweed`, `photodo`, `goswift`), `features/xr/`, `build-logic/`, `core/`, or `gradle/libs.versions.toml` (every needed library is already in `gradle/libs.versions.toml`).
2. **Do NOT Touch the Two-Pillar Front Page:** Keep `GotMindFrontPageScreen` strictly two pillars (`GAMES` and `ZEN`). Zen Tea is entered from inside the **ZEN** hub (`ZenHomeScreen`), NOT as a third Front Page card.
3. **Zero Feature-to-Feature Coupling:** `:applications:gotmind:features:tea` MUST NOT depend on `:applications:gotmind:features:calm` (nor vice versa). Share models via `:applications:gotmind:model`, persistence/audio coordination via `:applications:gotmind:data`, and cross-feature navigation via `:applications:gotmind:apps:mobile`.
4. **Do NOT Copy Junk from `zen-tea.zip`:** NEVER copy or commit:
   - `com.example.*` package names or imports (refactor ALL code to `com.zoewave.probase.gotmind.*`)
   - `MainActivity.kt`, standalone `AndroidManifest.xml` `<application>`/`<activity>` tags, `app/build.gradle.kts`, `proguard-rules.pro`, `.env.example`, `metadata.json`, `design/*.html`, `TeaNavGraph.kt`, `gradlew`, `gradle/`, `ic_launcher*`, `mipmap-*`, or `img_launcher_foreground_*.jpg`
   - `ExampleUnitTest.kt`, `ExampleRobolectricTest.kt`, `ExampleInstrumentedTest.kt`
   - Duplicate font files (`fraunces.ttf`, `commissioner.ttf`, `fragment_mono.ttf` are already bundled in GotMind—do NOT add a second copy)
5. **Match ProBase Stack Exactly:**
   - **Navigation 3 ONLY** (`GotMindRoute` / `@Serializable` `NavKey`). **DO NOT** use Navigation 2 (`NavHost` / `androidx.navigation.compose`).
   - **Room 3 ONLY (`version = 1`, NO Migrations):** Keep `GotMindDatabase` at `version = 1`, `exportSchema = true`, zero `Migration` classes, and zero `fallbackToDestructiveMigration()`. Reuse the existing `SessionRecordEntity` table to log completed Tea Rituals into Personal Zen Progress.
   - **Hilt ONLY** (`@HiltViewModel`, `@Inject`, `@Singleton`, ProBase convention plugins `composetemplate.android.library`, `composetemplate.android.library.compose`, `composetemplate.android.hilt`).
   - **No New Permissions & 100% Local-First:** Zero new permissions (no `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `RECORD_AUDIO`, `AD_ID`, Health Connect, or network/AI calls).
   - **Theme & Light/Dark Compliance:** All 4 screens and `TeaComponents` MUST respect GotMind's Light & Dark `MaterialTheme.colorScheme`. NEVER hardcode `Color(0xFF0F0F0F)` or `Color(0xFF1E1E1E)`.
   - **Zero Leftovers:** ZERO `Log.d`, `println`, `// TODO`, `// FIXME`, `@Ignore`, `lint-baseline.xml`, or `abortOnError = false`.
   - **Never Weaken E2E Checks:** Only ADD Tea checks to `scripts/test_gotmind_e2e.sh`; never remove or downgrade existing assertions.

---

## PHASE 0 — READ-ONLY DISCOVERY (STOP & PRINT PLAN BEFORE EDITING)

Inspect these files before modifying anything:
1. Reference source (`zen-tea.zip`):
   - `TeaModels.kt`, `TeaPreferencesRepository.kt`, `TeaAudioEngine.kt`, `TeaViewModel.kt`, `TeaComponents.kt`, `TeaNavGraph.kt`, `strings.xml`
   - All 4 screens: `TeaCeremonyScreen.kt`, `SeasonalRitualsScreen.kt`, `TeaRitualSessionScreen.kt`, `TeaUtensilsGuideScreen.kt`
2. Existing GotMind modules to mirror their exact conventions:
   - `applications/gotmind/features/calm/**` (especially `ZenHomeScreen`, `PersonalZenProgressScreen`, `ZenAudioEngine`, `CalmRepository`, and how `fraunces.ttf` / `commissioner.ttf` / `fragment_mono.ttf` are loaded)
   - `applications/gotmind/database/**` (`GotMindDatabase`, `SessionRecordEntity`, `SessionRecordDao`, Hilt bindings)
   - `applications/gotmind/data/**` (`AppSettingsRepository` DataStore + `runCatching` enum guard pattern)
   - `applications/gotmind/apps/mobile/**` (`build.gradle.kts`, `GotMindRoute`, `MainActivity.kt`, `proguard-rules.pro`)
   - `applications/gotmind/analytics/**` (`FirebaseAnalyticsHelper`)
   - `scripts/test_gotmind_e2e.sh`

**CHECKPOINT 0:** Print a concise file-by-file plan covering:
- Exact files to create/edit across `:model`, `:data`, `:features:tea`, `:features:calm`, `:apps:mobile`, `Docs/`, and `scripts/test_gotmind_e2e.sh`.
- Exact `SessionRecordEntity` field mapping used when logging a completed Tea Ritual so it displays cleanly in `PersonalZenProgressScreen` (category/type label, title, durationMinutes, timestamp) with **zero Room schema change**.
- How typography/fonts will be shared without duplicating `.ttf` files.
- How `TeaAudioEngine` and `ZenAudioEngine` coordinate mutual exclusion so two audio engines never play simultaneously.

---

## PHASE 1 — MODEL, DATA, AUDIO COORDINATOR & PERSONAL ZEN PROGRESS WIRING

1. **`:applications:gotmind:model`**
   - Port `TeaModels.kt` to `com.zoewave.probase.gotmind.model` (or `.model.tea`). Keep pure Kotlin types with `@Serializable` where needed for Nav3 arguments.
2. **`:applications:gotmind:data`**
   - Port `TeaPreferencesRepository.kt` to `com.zoewave.probase.gotmind.data.repository` with Hilt DI (`@Singleton`, `@Inject constructor`).
   - **Mandatory Hardening:** Wrap EVERY enum `.valueOf(...)` call in `runCatching { ... }.getOrDefault(...)` so corrupt DataStore values never crash.
   - **Shared Zen Session Recording (Personal Zen Progress Integration):** Create a clean Hilt-bound repository/logger in `:applications:gotmind:data` (e.g., `ZenSessionHistoryRepository` wrapping `SessionRecordDao` from `:applications:gotmind:database`) so `:features:tea` can record completed Tea Rituals into `SessionRecordEntity` without depending on `:features:calm`. Verify `PersonalZenProgressScreen` reads and displays tea ritual sessions (total minutes, session count, streak, recent history) accurately alongside Meditation/Breathing/Mindfulness/Quiet Time sessions.
   - **Shared Audio Exclusivity Coordinator:** Add a lightweight `@Singleton` `GotMindAudioCoordinator` in `:applications:gotmind:data` (holding a weak/active stop callback) so whenever `TeaAudioEngine` starts playing it stops any active `ZenAudioEngine` playback, and whenever `ZenAudioEngine` starts playing it stops any active `TeaAudioEngine` playback.
3. **`:applications:gotmind:database`:**
   - Do **NOT** bump `GotMindDatabase` version (keep `version = 1`, `exportSchema = true`, existing `1.json` intact unless a non-breaking query helper is added to `SessionRecordDao`).

**CHECKPOINT 1 — VERIFY BEFORE MOVING ON:**
```bash
./gradlew :applications:gotmind:model:testDebugUnitTest \
          :applications:gotmind:database:testDebugUnitTest \
          :applications:gotmind:data:testDebugUnitTest
```
All three must compile and pass with 0 errors.

---

## PHASE 2 — `:applications:gotmind:features:tea` MODULE, IMAGE OPTIMIZATION & NAV3 WIRING

1. **Create `:applications:gotmind:features:tea`:**
   - Register `:applications:gotmind:features:tea` in `settings.gradle.kts`.
   - Create `applications/gotmind/features/tea/build.gradle.kts` mirroring `:applications:gotmind:features:memblox` / `:features:calm` (using ProBase convention plugins, `namespace = "com.zoewave.probase.gotmind.features.tea"`, and `libs.*` aliases only).
   - Add `implementation(project(":applications:gotmind:features:tea"))` to `applications/gotmind/apps/mobile/build.gradle.kts`.
2. **Optimize the 3 Hero Images (DO NOT Copy Raw ~2.6 MB JPEGs):**
   - Convert ONLY the 3 real hero photos from `zen-tea.zip` to **lossy WebP (quality 78–80%, EXIF stripped)** (using `cwebp`, Python `Pillow`, or `sips`/ImageMagick—target < 250 KB each, total < 700 KB) and drop the numeric timestamps from their names:
     - `img_tea_ceremony_hero.webp`
     - `img_tea_seasons_still_life.webp`
     - `img_tea_utensils_flatlay.webp`
   - Place them in `applications/gotmind/features/tea/src/main/res/drawable-nodpi/`.
   - **Skip** `img_launcher_foreground_1797710668295.jpg` completely.
3. **Port `TeaAudioEngine.kt`:**
   - Place in `com.zoewave.probase.gotmind.features.tea.audio` behind an injectable interface (e.g., `TeaAudioController`) for clean JVM unit testing.
   - Register with `GotMindAudioCoordinator` so starting Tea audio stops `ZenAudioEngine` and vice versa.
   - Guarantee `AudioTrack` / audio coroutines stop and release cleanly on pause, stop, screen exit, and `TeaViewModel.onCleared()`.
4. **Port `TeaViewModel.kt`:**
   - Convert to `@HiltViewModel` injecting `TeaPreferencesRepository`, `ZenSessionHistoryRepository` (for Personal Zen Progress logging), `TeaAudioController`, and GotMind's analytics helper (`FirebaseAnalyticsHelper` / analytics interface) to log anonymized tea ritual start/completion events (zero PII).
   - When a user completes a Tea Ritual session (in `TeaRitualSessionScreen`), log the completed session (ritual title, elapsed/configured duration in minutes, timestamp, tea category) into `SessionRecordEntity` via `ZenSessionHistoryRepository` so it immediately updates **Personal Zen Progress** (total mindful minutes, completed sessions, streak).
   - Ensure `onCleared()` stops and releases `TeaAudioController`.
5. **Port UI & Resources:**
   - Port `TeaComponents.kt` and all 4 screens (`TeaCeremonyScreen`, `SeasonalRitualsScreen`, `TeaRitualSessionScreen`, `TeaUtensilsGuideScreen`) into `com.zoewave.probase.gotmind.features.tea.ui`.
   - Use GotMind's existing `MaterialTheme.colorScheme` and `MaterialTheme.typography` (do NOT bundle duplicate `.ttf` fonts in `:features:tea`). Support Light & Dark themes cleanly with zero hardcoded `0xFF0F0F0F` / `0xFF1E1E1E`.
   - Namespace ALL string keys with `tea_` in `features/tea/src/main/res/values/strings.xml` so there are zero resource collisions.
   - Add clear `Modifier.testTag(...)` tags for primary navigation cards and ritual start/complete controls.
6. **Wire Entry Point & Navigation 3:**
   - In `ZenHomeScreen` (`:features:calm`), add a **Zen Tea** card/entry that invokes a callback `onZenTeaClick: () -> Unit` (no dependency on `:features:tea`).
   - In `:applications:gotmind:apps:mobile`, add `@Serializable` Navigation 3 routes in `GotMindRoute` for all 4 Tea destinations (`TeaCeremony`, `SeasonalRituals`, `TeaRitualSession(...)`, `TeaUtensilsGuide`), wire `onZenTeaClick` to `GotMindRoute.TeaCeremony`, and handle back navigation cleanly.
   - Confirm `proguard-rules.pro` preserves any new `@Serializable` Nav3 routes for R8.
   - Check `versionCode` in `applications/gotmind/apps/mobile/build.gradle.kts` (keep aligned with `Docs/PlayStore/Release/Release.md`—bump if instructed or confirm current value in the final report).

**CHECKPOINT 2 — VERIFY BEFORE MOVING ON:**
```bash
./gradlew :applications:gotmind:apps:mobile:processReleaseMainManifest \
          :applications:gotmind:apps:mobile:assembleDebug \
          :applications:gotmind:apps:mobile:lintRelease
```
Verify: 0 compile errors, `lintRelease` has **0 Fatal, 0 Error**, and zero newly added permissions in the merged release manifest.

---

## PHASE 3 — MANDATORY AUTOMATED TESTS (ZERO `@Ignore`, ZERO PLACEHOLDERS)

Write real, passing unit & instrumentation tests using libraries already in `libs.versions.toml`:

1. **`TeaAudioEngineTest`** (`features/tea/src/test/...`):
   - Verify start/stop/chime/ambient state transitions, volume clamping, `GotMindAudioCoordinator` mutual exclusion with another active player, and clean `release()` on JVM without crashing.
2. **`TeaViewModelTest`** (`features/tea/src/test/...`):
   - Verify initial state, selecting a tea / seasonal ritual, stepping through and completing a Tea Ritual session, verifying **Personal Zen Progress logging** (`ZenSessionHistoryRepository.recordSession(...)` is called with the expected duration/title/category on completion and NOT called if cancelled prematurely), analytics logging, and audio cleanup in `onCleared()`.
3. **`TeaPreferencesRepositoryTest`** (`data/src/test/...`):
   - Verify reading/writing preferences AND verify corrupted/unknown enum values in DataStore fall back safely to defaults without throwing.
4. **Personal Zen Progress Integration Test** (`data/src/test/...` or `database/src/test/...`):
   - Verify a completed Tea Ritual logged via `ZenSessionHistoryRepository` persists in `GotMindDatabase` (`SessionRecordEntity`) and is included in Personal Zen Progress totals/streaks.
5. **Compose + Nav3 Instrumentation Smoke Test** (`apps/mobile/src/androidTest/...`):
   - Extend your instrumentation suite to verify navigating `Front Page -> ZEN -> Zen Tea -> Seasonal Rituals / Utensils Guide / Tea Ritual Session` without crashing.

**CHECKPOINT 3 — VERIFY BEFORE MOVING ON:**
```bash
./gradlew :applications:gotmind:features:tea:testDebugUnitTest \
          :applications:gotmind:features:calm:testDebugUnitTest \
          :applications:gotmind:data:testDebugUnitTest \
          :applications:gotmind:database:testDebugUnitTest \
          :applications:gotmind:model:testDebugUnitTest \
          :applications:gotmind:apps:mobile:testDebugUnitTest \
          :applications:gotmind:apps:mobile:assembleDebugAndroidTest
```
Every suite must pass with 0 failures, 0 errors, and 0 skipped tests.

---

## PHASE 4 — DOCS & PLAY STORE PARITY

Update under `applications/gotmind/Docs/`:
1. `Privacy_Policy.md`: Add Zen Tea Ceremonies / Seasonal Tea Rituals under the Mental Wellness / Zen local-first description (still 100% local storage, general relaxation/mindfulness only, no medical claims).
2. `Data_Deletion_Instructions.md`: Mention Tea Ritual preferences/history under local data deleted upon uninstall/clear storage.
3. `PlayStore.md`: Add **Zen Tea** (Guided Tea Ceremonies, Seasonal Tea Rituals, Step-by-Step Brewing & Mindfulness, Utensils Guide) under the Zen pillar copy.
4. `Docs/PlayStore/Release/Release.md`: Update release notes with Zen Tea integration.

---

## PHASE 5 — UPDATE `scripts/test_gotmind_e2e.sh` (ADDITIVE ONLY)

Surgically update `scripts/test_gotmind_e2e.sh` without weakening or removing ANY existing check:

1. **Section 2 (`MODULE_DIRS`):** Add `"${GOTMIND_DIR}/features/tea"`.
2. **Section 3 (Mandatory GotMind Unit Test Suites):** Add mandatory assertions for:
   - `"TeaViewModel|ZenTeaViewModel|Zen Tea ViewModel Unit Tests"`
   - `"TeaAudioEngine|ZenTeaAudioEngine|Zen Tea Audio Engine Unit Tests"`
   - `"TeaPreferencesRepository|ZenSessionHistoryRepository|Zen Tea Preferences / Session Logging Unit Tests"`
3. **Section 5B (Asset & Hygiene Checks):**
   - Confirm no unoptimized timestamped `img_tea_*_[0-9]*.jpg` or duplicate `fraunces.ttf`/`commissioner.ttf`/`fragment_mono.ttf` files exist inside `applications/gotmind/features/tea`.
4. **Section 6 (Store Copy & Privacy Policy Parity):**
   - Verify `PlayStore.md` mentions **Tea** alongside MemBlox, SoundMind/MindWave, and Meditation/Zen.
5. **Section 8 (R8 Symbol Survival):**
   - Add a dedicated per-symbol Zen Tea R8 check verifying `TeaViewModel`, `TeaAudioEngine`, and `TeaPreferencesRepository` exist in release `mapping.txt` (prevents OR-masking).
6. **Section 11 (Human-Only Sign-Offs):**
   - Update the Device Smoke Test manual checklist to include Zen Tea (all 4 screens, audio mutual exclusion with Zen Soundscapes, and confirming a completed Tea Ritual increments Personal Zen Progress across app restarts).

---

## PHASE 6 — FINAL VERIFICATION GATE (MANDATORY BEFORE FINISHING)

Run the FULL script WITHOUT `--fast` from the repo root:
```bash
./scripts/test_gotmind_e2e.sh
```
*(If outbound internet is blocked, run `./scripts/test_gotmind_e2e.sh --offline` and state that explicitly.)*

### Required Exit Criteria:
- `FAIL   : 0`
- All existing 47+ unit tests AND all new Zen Tea unit tests PASS (0 failed, 0 errors, 0 skipped).
- `lintRelease`: 0 Fatal, 0 Error.
- `bundleRelease`: R8 enabled (`mapping.txt` generated, `proguard_map=True`, `baseline.prof` bundled, 16 KB ELF alignment PASSED, AAB size checked).
- Merged manifest: `minSdk=34`, `targetSdk=37`, zero leaked/banned permissions, zero `POST_NOTIFICATIONS`.
- `GotMindDatabase` remains at `version = 1` with `exportSchema = true` and zero migrations / zero `fallbackToDestructiveMigration()`.
- `git status`: ZERO edits outside `applications/gotmind/**`, `settings.gradle.kts`, and `scripts/test_gotmind_e2e.sh`.

### Final Report Format:
When done, output ONLY:
1. Exact `FINAL END-TO-END SCOREBOARD` from `./scripts/test_gotmind_e2e.sh` (without `--fast`), plus Section 3 JUnit totals and Section 8 AAB size.
2. Output of `git status --short`.
3. Confirmation of the 3 compressed WebP hero image sizes, `GotMindDatabase` version (`1`), and `versionCode` / `versionName`.
4. Any remaining `WARN` items (e.g., `LIVE POLICY DRIFT` before pushing updated `Privacy_Policy.md` to `main`, or `debug_syms=0`) and why they are safe.

```

After the agent finishes, check that the AAB stays near **~13.5–14 MB** (confirming the 2.6 MB of JPEGs were properly converted to WebP and fonts weren't duplicated), push the updated `Privacy_Policy.md` and `Data_Deletion_Instructions.md` to `main`, and run `./scripts/test_gotmind_e2e.sh --device` on your test phone before signing for Google Play.