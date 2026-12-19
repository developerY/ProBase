Before pasting the prompt below, four catches from `got-mind-learning.zip` and your updated 3-pillar Front Page are baked directly into the guardrails:

* **Drop the duplicate stub screens:** `got-mind-learning.zip` includes standalone `GamesScreen.kt` and `ZenScreen.kt` demos—the prompt explicitly forbids porting them so your real Games and Zen pillars stay untouched, while mapping `ProfileScreen.kt` cleanly to the local-first **My Learning** (`Learn___My_Learning.html`) progress view with zero account/login chrome.


* **Coordinate `AmbientSoundPlayer.kt`:** The Learn zip ships its own audio player, so the prompt wires it into your shared audio coordinator (stopping `ZenAudioEngine`/`TeaAudioEngine` cleanly) with full `onCleared()` release and zero new permissions.


* **Shrink the ~2.16 MB of JPEGs & skip duplicate fonts:** The 3 lesson hero JPEGs (`img_japanese_chado`, `img_ocean_tides`, `img_cosmos_path`) get converted to lossy WebP in `res/drawable-nodpi/` (target < 100 KB each), while `ic_gotmind_foreground_*.jpg` and the 3 duplicate `.ttf` fonts are skipped.


* **Zero Room changes:** Learn uses DataStore (`UserPreferencesStore.kt`) plus an in-memory catalog (`SampleCatalog.kt`), so `GotMindDatabase` remains untouched at `version = 1`.



---

### Strict, Checkpointed Coding-Agent Prompt (`:applications:gotmind:features:learn`)

```markdown
# TASK: Integrate Learn (`got-mind-learning.zip`) into GotMind (`ProBase`)

You are integrating the standalone reference app **GotMind Learning** (`got-mind-learning.zip`) into GotMind's existing **Learn** shell inside `ProBase` (`applications/gotmind/`) as a clean, isolated feature module `:applications:gotmind:features:learn` wired into the 3-pillar Front Page and bottom navigation (`Games` · `Learn` · `Zen`).

Follow EVERY rule, phase, and checkpoint in exact order. Do NOT skip steps. Do NOT guess APIs—read existing GotMind modules first and mirror their exact conventions. You are NOT done until `./scripts/test_gotmind_e2e.sh` runs to completion (WITHOUT `--fast`) with **0 FAIL**.

---

## HARD RED LINES (VIOLATING ANY OF THESE = FAILURE)

1. **Strict Scope:** ONLY create or edit files under:
   - `applications/gotmind/**`
   - `settings.gradle.kts` (ONLY if `:applications:gotmind:features:learn` is not already registered)
   - `scripts/test_gotmind_e2e.sh`
   - **NEVER** modify sibling apps (`applications/ashbike`, `kocolor`, `seaweed`, `photodo`, `goswift`), `features/xr/`, `build-logic/`, `core/`, or `gradle/libs.versions.toml` (every needed library is already in `gradle/libs.versions.toml`).
2. **Preserve the Existing 3-Pillar Shell & Sibling Pillars:**
   - Do **NOT** break or alter the 3-pillar Front Page (`GAMES` / `LEARN` / `ZEN`) or the bottom navigation bar (`Games` / `Learn` / `Zen`) and top-right Settings gear.
   - **NEVER** port `GamesScreen.kt` or `ZenScreen.kt` from `got-mind-learning.zip`—those are standalone demo stubs that would duplicate GotMind's real `:features:games`, `:features:memblox`, `:features:mindwave`, `:features:calm`, and `:features:tea` modules.
3. **Zero Feature-to-Feature Coupling:** `:applications:gotmind:features:learn` MUST NOT depend on `:features:calm`, `:features:tea`, `:features:games`, `:features:memblox`, `:features:mindwave`, `:features:leaderboard`, or `:features:settings`. Share models via `:applications:gotmind:model`, persistence/audio coordination via `:applications:gotmind:data`, analytics via `:applications:gotmind:analytics`, and cross-feature navigation callbacks via `:applications:gotmind:apps:mobile`.
4. **Do NOT Copy Junk from `got-mind-learning.zip`:** NEVER copy or commit:
   - `com.example.*` package names or imports (refactor ALL code to `com.zoewave.probase.gotmind.*`)
   - `MainActivity.kt` (inspect it ONLY to understand Learn's internal tabs/routes, then discard it)
   - Standalone `AndroidManifest.xml` `<application>`/`<activity>` tags, `app/build.gradle.kts`, `proguard-rules.pro`, `.env.example`, `metadata.json`, `design/*.html`, `gradlew`, `gradle/`, `ic_launcher*`, `mipmap-*`, or `ic_gotmind_foreground_1797719978087.jpg`
   - `GamesScreen.kt`, `ZenScreen.kt`, or any fake account/login/cloud-sync UI
   - `ExampleUnitTest.kt`, `ExampleRobolectricTest.kt`, `ExampleInstrumentedTest.kt`
   - Duplicate font files (`fraunces.ttf`, `commissioner.ttf`, `fragment_mono.ttf` are already bundled in GotMind—do NOT add a second copy)
   - Unoptimized timestamped JPEGs (`img_*_[0-9]*.jpg`)
5. **Match ProBase Stack Exactly:**
   - **Navigation 3 ONLY** (`GotMindRoute` / `@Serializable` `NavKey`). **DO NOT** use Navigation 2 (`NavHost` / `androidx.navigation.compose`).
   - **Room 3 (`version = 1`, ZERO Schema Changes):** `got-mind-learning.zip` uses DataStore (`UserPreferencesStore.kt`) and a static catalog (`SampleCatalog.kt`), with no Room database. Keep `GotMindDatabase` at `version = 1` with `exportSchema = true`, zero `Migration` classes, and zero `fallbackToDestructiveMigration()`.
   - **Hilt ONLY** (`@HiltViewModel`, `@Inject`, `@Singleton`, ProBase convention plugins `composetemplate.android.library`, `composetemplate.android.library.compose`, `composetemplate.android.hilt`).
   - **No New Permissions & 100% Local-First:** Zero new permissions (no `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `RECORD_AUDIO`, `AD_ID`, Health Connect, or network/AI calls).
   - **Theme & Light/Dark Compliance:** All Learn screens and components MUST respect GotMind's Light & Dark `MaterialTheme.colorScheme` (matching the emerald-green Learn accent from the Front Page). NEVER hardcode `Color(0xFF0F0F0F)` or `Color(0xFF1E1E1E)`.
   - **Zero Leftovers:** ZERO `Log.d`, `println`, `// TODO`, `// FIXME`, `@Ignore`, `lint-baseline.xml`, or `abortOnError = false`.
   - **Never Weaken E2E Checks:** Only ADD Learn checks to `scripts/test_gotmind_e2e.sh`; never remove or downgrade existing assertions.

---

## PHASE 0 — READ-ONLY DISCOVERY (STOP & PRINT PLAN BEFORE EDITING)

Inspect these files before modifying anything:
1. Reference source (`got-mind-learning.zip`):
   - `MainActivity.kt` (to see internal Learn tab/navigation wiring only)
   - `Models.kt`, `SampleCatalog.kt`, `UserPreferencesStore.kt`, `AmbientSoundPlayer.kt`
   - `LearnViewModel.kt`, `GotMindChrome.kt`, `strings.xml`
   - The 6 real Learn screens:
     - `DiscoverScreen.kt` (Daily Discovery / Learn Home)
     - `PathsScreen.kt` (Learning Paths)
     - `ExploreScreen.kt` (Explore Knowledge)
     - `SavedScreen.kt` (Saved & Vocabulary)
     - `LessonDetailScreen.kt` (Interactive Lesson Reader, e.g. Ocean Tides, Japanese Chado, Cosmos)
     - `ProfileScreen.kt` (inspect carefully: maps to `Learn___My_Learning.html` — port ONLY local-first **My Learning** progress/stats/streaks, strip any duplicate global settings or fake profile/account controls)
2. Existing GotMind codebase to mirror exact patterns:
   - Whatever Learn shell files already exist under `applications/gotmind/` (check `applications/gotmind/features/learn/**` and `applications/gotmind/apps/mobile/**`)
   - `applications/gotmind/features/calm/**` and `applications/gotmind/features/tea/**` (for module conventions, font usage, audio coordination, and adaptive UI styling)
   - `applications/gotmind/model/**`
   - `applications/gotmind/data/**` (`AppSettingsRepository`, `TeaPreferencesRepository`, `GotMindAudioCoordinator` if present)
   - `applications/gotmind/analytics/**` (`FirebaseAnalyticsHelper`)
   - `applications/gotmind/apps/mobile/**` (`build.gradle.kts`, `GotMindRoute`, `MainActivity.kt`, `proguard-rules.pro`)
   - `scripts/test_gotmind_e2e.sh`

**CHECKPOINT 0:** Output a concise file-by-file plan covering:
- Exact files to create/replace across `:model`, `:data`, `:features:learn`, `:apps:mobile`, `Docs/`, and `scripts/test_gotmind_e2e.sh`.
- How the existing Learn shell routes/tabs connect cleanly into Discover, Paths, Explore, Saved/Vocabulary, My Learning, and Lesson Detail (with zero nested duplicate bottom nav bars clashing with GotMind's main `Games | Learn | Zen` bottom bar).
- How `AmbientSoundPlayer` coordinates with `ZenAudioEngine` / `TeaAudioEngine` via `GotMindAudioCoordinator`.
- Confirmation that `GamesScreen.kt` and `ZenScreen.kt` from the zip will NOT be ported.

---

## PHASE 1 — MODEL, CATALOG, PREFERENCES & AUDIO COORDINATION

1. **`:applications:gotmind:model`**
   - Port `Models.kt` to `com.zoewave.probase.gotmind.model.learn` (rename generic types if they collide with existing GotMind models, e.g. prefix with `Learn*` where needed). Keep pure Kotlin types with `@Serializable` where needed for Navigation 3 route arguments.
2. **`:applications:gotmind:data`**
   - Port `SampleCatalog.kt` as `LearnCatalog` (in `com.zoewave.probase.gotmind.data.catalog`, mirroring `ZenCatalog`) and verify every lesson, path, topic, and vocabulary entry has unique non-empty IDs and valid drawable references.
   - Port `UserPreferencesStore.kt` as `LearnPreferencesRepository` (in `com.zoewave.probase.gotmind.data.repository`, `@Singleton`, `@Inject constructor`, DataStore-backed for completed lessons, bookmarked/saved items, saved vocabulary, daily streak, and reading/audio preferences).
   - **Mandatory Hardening:** Wrap EVERY enum `.valueOf(...)` call in `runCatching { ... }.getOrDefault(...)` so corrupt DataStore values never crash.
   - Ensure `GotMindAudioCoordinator` exists in `:applications:gotmind:data` (reuse if already created for Zen/Tea; otherwise create a lightweight `@Singleton` coordinator holding the active stop callback) so Learn ambient audio, Zen audio, and Tea audio are mutually exclusive.

**CHECKPOINT 1 — VERIFY BEFORE MOVING ON:**
```bash
./gradlew :applications:gotmind:model:testDebugUnitTest \
          :applications:gotmind:database:testDebugUnitTest \
          :applications:gotmind:data:testDebugUnitTest
```
All three must compile and pass with 0 errors.

---

## PHASE 2 — `:applications:gotmind:features:learn` MODULE, IMAGE OPTIMIZATION & NAV3 WIRING

1. **Set Up `:applications:gotmind:features:learn`:**
   - Reuse the existing `:applications:gotmind:features:learn` shell module if already created; otherwise create it and register it in `settings.gradle.kts`.
   - Ensure `applications/gotmind/features/learn/build.gradle.kts` mirrors `:applications:gotmind:features:tea` / `:features:calm` (`composetemplate.android.library`, `composetemplate.android.library.compose`, `composetemplate.android.hilt`, `namespace = "com.zoewave.probase.gotmind.features.learn"`, `libs.*` aliases only).
   - Confirm `implementation(project(":applications:gotmind:features:learn"))` is wired in `applications/gotmind/apps/mobile/build.gradle.kts`.
2. **Optimize the 3 Lesson Hero Images (DO NOT Copy Raw ~2.16 MB JPEGs):**
   - Convert ONLY the 3 lesson images from `got-mind-learning.zip` into **lossy WebP (`max width 1080px`, quality `76`, `-m 6`, `-noalpha`, `-metadata none`)**—target < 100 KB each—and strip numeric timestamps from their names:
     - `img_learn_ocean_tides.webp` (from `img_ocean_tides_1797719975904.jpg`)
     - `img_learn_cosmos_path.webp` (from `img_cosmos_path_1797719976189.jpg`)
     - `img_learn_japanese_chado.webp` (from `img_japanese_chado_1797719976251.jpg`)
   - Place them in `applications/gotmind/features/learn/src/main/res/drawable-nodpi/` (you may use `./scripts/optimize_drawables.sh --opaque` if present in the repo, or `cwebp`).
   - **Skip** `ic_gotmind_foreground_1797719978087.jpg` completely.
3. **Port `AmbientSoundPlayer.kt`:**
   - Place in `com.zoewave.probase.gotmind.features.learn.audio` behind a testable interface (`LearnAmbientAudioController`).
   - Register with `GotMindAudioCoordinator` so starting Learn ambient reading sound stops `ZenAudioEngine` / `TeaAudioEngine`, and vice versa.
   - Guarantee all `AudioTrack` / coroutine playback stops and releases cleanly on pause, stop, lesson exit, and `LearnViewModel.onCleared()`.
   - Zero new manifest permissions.
4. **Port `LearnViewModel.kt`:**
   - Convert to `@HiltViewModel` injecting `LearnCatalog`, `LearnPreferencesRepository`, `LearnAmbientAudioController`, and GotMind's analytics helper (`FirebaseAnalyticsHelper` / analytics interface) to log anonymized lesson open / lesson complete / path progress events (zero PII).
   - Support completing lessons, bookmarking/saving lessons & vocabulary words, filtering/searching in Explore, toggling ambient reading sound, and computing My Learning stats/streaks.
   - Ensure `onCleared()` stops and releases `LearnAmbientAudioController`.
5. **Port UI & Resources (Clean Chrome — No Double Bottom Bar!):**
   - Port only the Learn-specific components from `GotMindChrome.kt` (rename to `LearnComponents.kt`, stripping any duplicate app-level bottom bar or global navigation drawer).
   - Port all 6 real Learn screens into `com.zoewave.probase.gotmind.features.learn.ui`:
     - `DiscoverScreen.kt` (with clean in-section tabs/chips/cards to jump between **Discover**, **Paths**, **Explore**, **Saved**, and **My Learning** without fighting GotMind's main `Games | Learn | Zen` bottom navigation bar)
     - `PathsScreen.kt`
     - `ExploreScreen.kt`
     - `SavedScreen.kt`
     - `MyLearningScreen.kt` (ported from `ProfileScreen.kt` / `Learn___My_Learning.html` — local-first progress, completed count, streak, saved vocabulary count, NO fake login/account UI)
     - `LessonDetailScreen.kt` (renders full lesson content, key takeaways, vocabulary highlights, optional ambient sound toggle, save/bookmark toggle, and "Mark Complete" action)
   - Respect GotMind's Light & Dark `MaterialTheme.colorScheme` and existing bundled typography (`Fraunces` / `Commissioner` / `Fragment Mono` — NO duplicate `.ttf` files, NO hardcoded `Color(0xFF0F0F0F)` / `Color(0xFF1E1E1E)`).
   - Namespace ALL string keys with `learn_` in `features/learn/src/main/res/values/strings.xml` so there are zero resource collisions.
   - Add clear `Modifier.testTag(...)` tags for Discover, Paths, Explore, Saved, My Learning, lesson cards, bookmark toggle, and complete-lesson button.
6. **Wire Navigation 3 in `:applications:gotmind:apps:mobile`:**
   - Replace the temporary Learn placeholder/shell destination with the full Learn experience using `@Serializable` Navigation 3 routes in `GotMindRoute`:
     - Learn Hub (`LearnDiscover` / existing Learn root route)
     - `LearnPaths`, `LearnExplore`, `LearnSaved`, `LearnMyLearning`, `LearnLessonDetail(lessonId: String)`
   - Ensure tapping the **LEARN** card on the Front Page OR tapping the **Learn** tab in the bottom navigation bar opens the full Learn experience smoothly, and back navigation returns cleanly without trapping the user.
   - Confirm `proguard-rules.pro` preserves any new `@Serializable` Nav3 routes for R8.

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

1. **`LearnCatalogTest`** (`data/src/test/...` or `features/learn/src/test/...`):
   - Verify lessons, learning paths, explore topics, and vocabulary entries are non-empty, have unique IDs, valid positive reading times, and valid path-to-lesson references.
2. **`LearnPreferencesRepositoryTest`** (`data/src/test/...`):
   - Verify saving/toggling completed lessons, bookmarks, vocabulary, streaks, and preferences AND verify corrupted/unknown enum strings in DataStore safely fall back to defaults without throwing.
3. **`AmbientSoundPlayerTest`** (`features/learn/src/test/...`):
   - Verify start/stop/volume bounds, `GotMindAudioCoordinator` mutual exclusion with another active audio player, and clean `release()` on JVM without crashing.
4. **`LearnViewModelTest`** (`features/learn/src/test/...`):
   - Verify initial Discover state, opening a lesson, completing a lesson (persists via `LearnPreferencesRepository` + logs analytics), toggling saved lessons/vocabulary, filtering/searching in Explore, toggling ambient reading sound, and releasing audio in `onCleared()`.
5. **Compose + Nav3 Instrumentation Smoke Test** (`apps/mobile/src/androidTest/...`):
   - Extend your instrumentation suite to verify navigating `Front Page -> LEARN -> Discover / Paths / Explore / Saved / My Learning -> Lesson Detail` (including back navigation) without crashing.

**CHECKPOINT 3 — VERIFY BEFORE MOVING ON:**
```bash
./gradlew :applications:gotmind:features:learn:testDebugUnitTest \
          :applications:gotmind:data:testDebugUnitTest \
          :applications:gotmind:database:testDebugUnitTest \
          :applications:gotmind:model:testDebugUnitTest \
          :applications:gotmind:apps:mobile:testDebugUnitTest \
          :applications:gotmind:apps:mobile:assembleDebugAndroidTest
```
Every suite must pass with 0 failures, 0 errors, and 0 skipped tests.

---

## PHASE 4 — DOCS & PLAY STORE PARITY

Update under `applications/gotmind/Docs/` so all docs reflect all **three pillars** (**Games**, **Learn**, **Zen**):
1. `Privacy_Policy.md`: Cover **Learn** (Daily Discovery, Learning Paths, Explore Knowledge, Saved & Vocabulary, My Learning progress) under the 100% local-first description (no accounts, no cloud sync, no ads, general education & wellness only).
2. `Data_Deletion_Instructions.md`: Include completed lessons, learning paths progress, bookmarks, and saved vocabulary under Local Data deleted upon uninstall or clearing app storage.
3. `PlayStore.md`: Update store listing copy to highlight all three pillars — **Games** (MemBlox, SoundMind), **Learn** (Daily Discovery, Learning Paths, Explore Knowledge, Saved & Vocabulary, My Learning), and **Zen** (Guided Meditation, Breathing, Mindfulness, Soundscapes, Quiet Time, Zen Tea, Personal Zen Progress).
4. `Docs/PlayStore/Release/Release.md`: Add/update the release notes for the full Learn integration.

---

## PHASE 5 — UPDATE `scripts/test_gotmind_e2e.sh` (ADDITIVE ONLY)

Surgically update `scripts/test_gotmind_e2e.sh` without weakening or removing ANY existing check:

1. **Section 2 (`MODULE_DIRS`):** Add `"${GOTMIND_DIR}/features/learn"`.
2. **Section 3 (Mandatory GotMind Unit Test Suites):** Add mandatory assertions for:
   - `"LearnViewModel|Learn ViewModel Unit Tests"`
   - `"LearnCatalog|SampleCatalog|Learn Catalog Unit Tests"`
   - `"AmbientSoundPlayer|LearnAmbientAudio|Learn Ambient Audio Unit Tests"`
   - `"LearnPreferencesRepository|UserPreferencesStore|Learn Preferences Repository Unit Tests"`
3. **Section 5B (Hygiene & Asset Checks):**
   - Extend the DataStore `.valueOf(` repository scanner to check both `*Repository.kt` AND `*Store.kt` under `${GOTMIND_DIR}/data`.
   - Confirm zero unoptimized timestamped `img_*_[0-9]*.jpg` files and zero duplicate `fraunces.ttf`/`commissioner.ttf`/`fragment_mono.ttf` files exist inside `applications/gotmind/features/learn`.
4. **Section 6 (Store Copy & Privacy Policy Parity):**
   - Verify `PlayStore.md` mentions **Learn** (or Learning Paths / Daily Discovery) alongside MemBlox, SoundMind/MindWave, Meditation/Zen, and Tea.
   - Verify `Privacy_Policy.md` mentions **Learn** / Learning alongside Meditation/Wellness, Crashlytics, and Analytics.
5. **Section 8 (R8 Symbol Survival):**
   - Add a dedicated per-symbol Learn R8 check verifying `LearnViewModel`, `LearnCatalog` (or `SampleCatalog`), `AmbientSoundPlayer`, and `LearnPreferencesRepository` exist in release `mapping.txt` (prevents OR-masking).
6. **Section 11 (Human-Only Sign-Offs):**
   - Update the Play Store Assets and Signed Release Device Smoke Test manual checklists to include **Learn** (Discover, Paths, Explore, Saved/Vocabulary, My Learning, Lesson Detail, ambient reading audio mutual exclusion, progress persistence across restarts, Light/Dark theme).

---

## PHASE 6 — FINAL VERIFICATION GATE (MANDATORY BEFORE FINISHING)

Run the FULL script WITHOUT `--fast` from the repo root:
```bash
./scripts/test_gotmind_e2e.sh
```
*(If outbound internet is blocked, run `./scripts/test_gotmind_e2e.sh --offline` and state that explicitly.)*

### Required Exit Criteria:
- `FAIL   : 0`
- All existing unit tests AND all new Learn unit tests PASS (0 failed, 0 errors, 0 skipped).
- `lintRelease`: 0 Fatal, 0 Error.
- `bundleRelease`: R8 enabled (`mapping.txt` generated, `proguard_map=True`, `baseline.prof` bundled, 16 KB ELF alignment PASSED).
- Merged manifest: `minSdk=34`, `targetSdk=37`, zero leaked/banned permissions, zero `POST_NOTIFICATIONS`.
- `GotMindDatabase` remains at `version = 1` with `exportSchema = true` and zero migrations / zero `fallbackToDestructiveMigration()`.
- `git status`: ZERO edits outside `applications/gotmind/**`, `settings.gradle.kts`, and `scripts/test_gotmind_e2e.sh`.

### Final Report Format:
When done, output ONLY:
1. Exact `FINAL END-TO-END SCOREBOARD` from `./scripts/test_gotmind_e2e.sh` (without `--fast`), plus Section 3 JUnit totals and Section 8 AAB size.
2. Output of `git status --short`.
3. Confirmation of the 3 compressed WebP image sizes under `features/learn`, confirmation that `GamesScreen.kt`/`ZenScreen.kt` stubs were NOT imported, `GotMindDatabase` version (`1`), and current `versionCode` / `versionName`.
4. Any remaining `WARN` items (e.g., `LIVE POLICY DRIFT` before pushing updated `Privacy_Policy.md` to `main`, or `debug_syms=0`) and why they are safe.

```

One small UI detail worth noting from your screenshot (`image_0e6a82.png`): on the Front Page, the bottom navigation bar has **Zen** highlighted with a pill indicator even though you are on the neutral Front Page hub. When your coder wires up the Learn routes, it is an easy 2-line polish to ensure no bottom-bar tab shows as selected on the Front Page (or hide the bottom bar on the Front Page until the user picks Games, Learn, or Zen).