# GotMind Production Readiness Evaluation

**Date:** 2026-11-27
**Scope:** `applications/gotmind` — app module `apps/mobile` (`com.zoewave.probase.gotmind`,
versionCode 7 / versionName 0.0.7) plus its `features/*`, `model`, `data`, `database`,
and `analytics` modules.
**Method:** static audit of sources, Gradle/manifest config, existing build outputs, and
the docs under `Docs/`. No fresh build or on-device run was performed for this review.

## Verdict

**Not production-ready yet — close for an Open Testing track, with work remaining
before a Production rollout.** The app has a clean modular architecture, working release
pipeline artifacts (AAB + ProGuard mapping + baseline profile), Crashlytics/Analytics
wiring, and solid privacy docs. The gaps are concentrated in five areas: release signing,
zero automated tests, an extremely high `minSdk`, placeholder UI shipped in the product,
and a few small manifest/config hygiene issues.

## Scorecard

| Area | Status | Notes |
|---|---|---|
| Build & release config | Needs work | Release AAB builds, but no `signingConfig`; APK output is unsigned |
| Crash reporting / analytics | Good | Crashlytics + Analytics via convention plugin; events logged |
| Automated tests | Missing | Zero unit/instrumentation tests across all modules |
| Code quality / architecture | Good | Clean MVVM + Hilt + Room + DataStore; no TODOs/secrets found |
| Data safety & privacy | Mostly ready | Local-first, AD_ID removed; no in-app privacy-policy link |
| Play policy compliance | Needs work | `minSdk 34` reach; 16 KB page-size packaging contradiction |
| Store listing assets | Good | Listing copy, icons, banners, screenshots present |
| UX completeness | Needs work | Disabled placeholder games and unreachable Classic mode ship in UI |

## What is in good shape

- **Modular architecture.** `apps/mobile` + `features/games|memblox|mindwave|leaderboard|settings`
  + `model|data|database|analytics`, with Hilt DI, Room 3 (`GotMindDatabase`, v1, three
  score tables), DataStore settings (`AppSettingsRepository`), and Navigation 3.
- **Release hardening on.** `apps/mobile/build.gradle.kts` enables R8 (`isMinifyEnabled`),
  resource shrinking, and `proguard-rules.pro` covers Serialization, SQLCipher, and Tink.
  Last build produced `mobile-release.aab` (12.5 MB), `mapping.txt`, and a baseline
  profile (`baseline.prof` in BUNDLE-METADATA).
- **Crashlytics + Analytics wired.** `composetemplate.android.application.firebase`
  applies `google-services` + `firebase-crashlytics` and adds Analytics/Crashlytics/
  Installations via the Firebase BOM. Gameplay events (`game_start`, `power_up_used`,
  `game_over`, `mindwave_game_over`, `engine_swapped`) are logged from the ViewModels.
- **No leaked secrets or debug leftovers.** No API keys, passwords, `Log.d`, `println`,
  TODO/FIXME found in module sources. `google-services.json` is committed, which is the
  normal Android practice.
- **Privacy posture is strong.** Local-first (Room + DataStore, no backend), no accounts,
  no ads, and `com.google.android.gms.permission.AD_ID` is explicitly removed in
  `apps/mobile/src/main/AndroidManifest.xml`. `Docs/Privacy_Policy.md` and
  `Docs/Data_Deletion_Instructions.md` exist, and Settings > About surfaces the Firebase
  installation ID so users can request analytics deletion — matching the deletion doc.
- **Store creative exists.** `Docs/PlayStore.md` listing copy, `Docs/PlayStore/Assets`,
  `Icon`, and 8 screenshots are in place.

## Blockers before a Production rollout

### 1. Release signing is not configured (blocker)
- `apps/mobile/build.gradle.kts` has no `signingConfig`, and the shared
  `AndroidApplicationConventionPlugin` does not provide one either.
- Evidence: `apps/mobile/build/outputs/apk/release/mobile-release-unsigned.apk`.
  A `GotMind.jks` keystore exists at `app/keys/GotMind.jks` but nothing references it.
- Action: add a `release` signing config (Play App Signing recommended; keep the upload
  key out of version control) and confirm the uploaded AAB is signed. This is consistent
  with the empty-release/versionCode trouble documented in
  `Docs/PlayStore/Release/Release.md`.

### 2. Zero automated tests (blocker)
- There are no `src/test` or `src/androidTest` source sets in any GotMind module
  (55 app Kotlin files, 0 test files). The game engines (`BaseMemBloxEngine`, 546 lines;
  `BaseMindWaveEngine`, 278 lines) are pure logic and highly testable.
- Action: at minimum add unit tests for engine state transitions/scoring, repository
  mapping, and DataStore defaults before Production. The `testImplementation(libs.junit)`
  declarations are already present.

### 3. `minSdk 34` drastically limits device reach (blocker — confirm intent)
- `gradle/libs.versions.toml`: `minSdk = 34` (Android 14+), `targetSdk/compileSdk = 37`.
  Shipping a casual memory game that excludes every device below Android 14 needs an
  explicit product decision; typical games target `minSdk 26–29`.
- Action: either lower `minSdk` (check API usage first) or record the decision. Note the
  16 KB page-size rule for `targetSdk 35+` apps makes item 5 time-sensitive either way.

### 4. Placeholder / dead UI ships in the product (blocker)
- `GamesScreen` shows disabled **NeuroLogic** and **PulseCheck** "COMING SOON" buttons,
  a disabled **GotMind Classic** button, and `SoundMind` still uses a
  `games_placeholder_1` string resource.
- `GotMindRoute.GotMindClassic` and its "tap to score" `GameScreen`/`GameViewModel`
  are unreachable from the UI — dead code in the release.
- Action: remove the placeholder buttons (or gate them behind a debug flag), delete or
  finish the Classic path, and rename the placeholder string resources.

### 5. Native-library packaging contradicts 16 KB page-size support (blocker)
- `AndroidApplicationConventionPlugin` sets `packaging.jniLibs.useLegacyPackaging = false`
  and then immediately `= true`; the second assignment wins, so the build ships legacy
  packaging while the comment claims 16 KB support. Google requires 16 KB page-size
  compatibility for apps targeting Android 15+ (this app targets SDK 37).
- Action: resolve to a single value, verify with the Play Console / `check_elf_alignment`
  guidance, and drop the stale comment.

## High-priority fixes (do before Open Testing)

1. **Remove the unused `POST_NOTIFICATIONS` permission** (`apps/mobile/src/main/AndroidManifest.xml`).
   No notification, channel, alarm, or WorkManager code exists in the app. An unneeded
   permission invites Play review questions and a needless runtime prompt.
2. **Fix the hardcoded About version.** Settings shows `GotMind v1.0.0`
   (`features/settings/.../values/strings.xml`) while `versionName` is `0.0.7`.
   Read the version from `BuildConfig`/`PackageManager` instead.
3. **Add an in-app privacy policy link.** The policy exists only as a repo doc. Play
   Console requires a hosted privacy-policy URL, and linking it from Settings > About
   matches the "changes posted within the App" promise in `Docs/Privacy_Policy.md`.
4. **Harden DataStore enum parsing.** `AppSettingsRepository` uses bare `valueOf(...)`
   on six preference keys; a single corrupt/renamed value crashes settings loading on
   every launch. Use `runCatching { valueOf(..) }.getOrDefault(..)`.
5. **Decide on `fallbackToDestructiveMigration()`.** Acceptable pre-launch at DB v1, but
   the first schema change after release will wipe all Hall of Fame scores. Plan real
   migrations (or export schema) starting with the production DB version.
6. **Drop or justify the AI asset pack.** `apps/mobile` includes
   `assetPacks += :features:ai:model_pack`, an on-demand pack containing only scripts
   (20 KB, `download_model.sh`/`getGemma.sh`) for a memory game with no AI feature.
   Remove the dependency if unused to simplify the listing and review.
7. **Sync store copy with the shipped app.** `Docs/PlayStore.md` describes only MemBlox,
   while the app ships MemBlox **and** SoundMind (MindWave). Either list both games or
   scope the copy deliberately.

## Medium / low priority

- **Hardcoded dark surfaces ignore the theme picker.** `MainActivity` (`Color(0xFF0F0F0F)`,
  `0xFF1E1E1E`), `SettingsScreen`, `LeaderboardScreen`, and game screens hardcode dark
  colors, so the Light theme setting has little visible effect. Migrate to
  `MaterialTheme.colorScheme` surfaces.
- **`allowBackup="true"` with no backup rules.** Fine for a game, but add a backup-rules
  file if you ever want to exclude caches/IDs, and confirm restore behavior for the Room
  DB + DataStore.
- **Analytics `getFirebaseId()` swallows all exceptions to `"Unknown"`.** Acceptable,
  but log to Crashlytics (non-fatal) so Firebase outages are visible.
- **`MindWaveEvent.NextLevel` is a silent no-op** (`MindWaveViewModel.handleEvent`).
  Remove the event or wire it to avoid confusion.
- **Single-language resources.** All strings are `values/`-only (English). Fine for
  initial launch; add a localization pass if targeting more locales.
- **Engine/settings sync edge.** `MemBloxViewModel` recreates the engine when the
  persisted engine type changes; mid-game settings changes reset progress. Consider
  deferring engine swaps until game end.
- **Commit hygiene.** `google-services.json` (5 client entries, shared `android-zoewave`
  project) and build outputs under `*/build/` are present in the working tree; ensure
  `build/` stays git-ignored and the Firebase project scoping is intentional.

## Suggested launch checklist

- [ ] `signingConfig` added; signed AAB verified (`jarsigner`/`bundletool`)
- [ ] `versionCode` bumped above every previous track upload (see `Release.md`)
- [ ] `minSdk` decision recorded (lower or explicitly keep 34)
- [ ] 16 KB page-size packaging verified
- [ ] Placeholder buttons / Classic dead code removed
- [ ] `POST_NOTIFICATIONS` removed (or the feature built)
- [ ] Unit tests for MemBlox/MindWave engines + repositories (green in CI)
- [ ] DataStore `valueOf` hardening + destructive-migration plan
- [ ] About version reads from package info
- [ ] Privacy policy hosted; URL in Play Console Data Safety + in-app link
- [ ] Store listing covers all shipped games; screenshots match current UI
- [ ] Release smoke test on a low-end + a large-screen device (adaptive nav paths)

## Files referenced

- `applications/gotmind/apps/mobile/build.gradle.kts`
- `applications/gotmind/apps/mobile/src/main/AndroidManifest.xml`
- `applications/gotmind/apps/mobile/src/main/java/.../mobile/MainActivity.kt`
- `applications/gotmind/apps/mobile/src/main/java/.../mobile/ui/GameViewModel.kt`
- `applications/gotmind/apps/mobile/src/main/java/.../mobile/ui/components/GameScreen.kt`
- `applications/gotmind/features/games/.../GamesScreen.kt`
- `applications/gotmind/features/memblox/.../MemBloxViewModel.kt`,
  `BaseMemBloxEngine.kt`
- `applications/gotmind/features/mindwave/.../MindWaveViewModel.kt`,
  `BaseMindWaveEngine.kt`
- `applications/gotmind/features/settings/.../SettingsViewModel.kt`,
  `SettingsScreen.kt`, `values/strings.xml`
- `applications/gotmind/model/.../GotMindRoute.kt`
- `applications/gotmind/data/.../AppSettingsRepository.kt`
- `applications/gotmind/database/.../GotMindDatabase.kt`, `di/DatabaseModule.kt`
- `applications/gotmind/analytics/.../FirebaseAnalyticsHelper.kt`
- `build-logic/convention/src/main/kotlin/.../AndroidApplicationConventionPlugin.kt`,
  `KotlinAndroid.kt`, `Firebase.kt`, `AndroidApplicationFirebaseConventionPlugin.kt`
- `gradle/libs.versions.toml`
- `Docs/PlayStore.md`, `Docs/Privacy_Policy.md`,
  `Docs/Data_Deletion_Instructions.md`, `Docs/PlayStore/Release/Release.md`
