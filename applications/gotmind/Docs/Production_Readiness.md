# GotMind Production Readiness Evaluation

**Date:** 2026-11-27
**Scope:** `applications/gotmind` — app module `apps/mobile` (`com.zoewave.probase.gotmind`,
versionCode 7 / versionName 0.0.7) plus its `features/*`, `model`, `data`, `database`,
and `analytics` modules.
**Method:** static audit of sources, Gradle/manifest config, existing build outputs, and
the docs under `Docs/`. No fresh build or on-device run was performed for this review.

## Verdict

**Nearly ready — fit for an Open Testing track, with a short list of fixes before a
Production rollout.** The app has a clean modular architecture, working release
pipeline artifacts (AAB + ProGuard mapping + baseline profile), Crashlytics/Analytics
wiring, and solid privacy docs. Per product decisions recorded below, the team targets
latest phones only (`minSdk 34` intentional), signs releases manually via Android
Studio, and intentionally ships two games with grayed placeholders for the rest —
so those items are no longer findings. Remaining gaps: zero automated tests, the 16 KB
page-size packaging question (especially relevant *because* latest phones are targeted),
and a few small manifest/config hygiene issues.

### Recorded product decisions (2026-11-27)

1. **Latest phones only** — `minSdk 34` is intentional, not a gap.
2. **Manual signing via Android Studio** — no Gradle `signingConfig` needed; Studio
   signs the release key correctly.
3. **Two games + gray placeholders** — shipping MemBlox and SoundMind with disabled
   placeholder buttons (GotMind Classic, NeuroLogic, PulseCheck) is the intended UX.

## Scorecard

| Area | Status | Notes |
|---|---|---|
| Build & release config | Good | Release AAB builds; signing done manually via Android Studio (decision) |
| Crash reporting / analytics | Good | Crashlytics + Analytics via convention plugin; events logged |
| Automated tests | Missing | Zero unit/instrumentation tests across all modules |
| Code quality / architecture | Good | Clean MVVM + Hilt + Room + DataStore; no TODOs/secrets found |
| Data safety & privacy | Mostly ready | Local-first, AD_ID removed; no in-app privacy-policy link |
| Play policy compliance | Needs work | 16 KB page-size packaging contradiction (`minSdk 34` intentional) |
| Store listing assets | Good | Listing copy, icons, banners, screenshots present |
| UX completeness | Good | Two games + gray placeholders is the intended design |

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

### 1. Zero automated tests (blocker)
- There are no `src/test` or `src/androidTest` source sets in any GotMind module
  (55 app Kotlin files, 0 test files). The game engines (`BaseMemBloxEngine`, 546 lines;
  `BaseMindWaveEngine`, 278 lines) are pure logic and highly testable.
- Action: at minimum add unit tests for engine state transitions/scoring, repository
  mapping, and DataStore defaults before Production. The `testImplementation(libs.junit)`
  declarations are already present.

### 2. Native-library packaging contradicts 16 KB page-size support (blocker)
- `AndroidApplicationConventionPlugin` sets `packaging.jniLibs.useLegacyPackaging = false`
  and then immediately `= true`; the second assignment wins, so the build ships legacy
  packaging while the comment claims 16 KB support. Google requires 16 KB page-size
  compatibility for apps targeting Android 15+ (this app targets SDK 37), and since
  this app targets latest phones only, its entire install base is 16 KB devices.
- Action: resolve to a single value, verify with the Play Console / `check_elf_alignment`
  guidance, and drop the stale comment.

## Downgraded from the original review (per product decisions)

- **Release signing** — no Gradle `signingConfig` needed; releases are signed manually
  via Android Studio. Recommend documenting the exact Studio signing flow (key alias,
  `GotMind.jks` location) alongside `Docs/PlayStore/Release/Release.md` so any team
  member can reproduce it, and confirming the uploaded AAB signature before each
  rollout (`jarsigner -verify` or `bundletool`).
- **`minSdk 34`** — intentional (latest phones only). No action.
- **Gray placeholders** — shipping MemBlox + SoundMind with disabled Classic /
  NeuroLogic / PulseCheck buttons is the intended UX. Remaining nit only: `SoundMind`
  still uses a `games_placeholder_1` string resource — rename it to a proper
  `games_soundmind` key for clarity. The unreachable Classic `GameScreen`/`GameViewModel`
  can stay as the future game stub or be removed; either way it is harmless.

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

- [ ] AAB signed via Android Studio; signature verified before upload
- [ ] Studio signing flow documented next to `Release.md`
- [ ] `versionCode` bumped above every previous track upload (see `Release.md`)
- [ ] 16 KB page-size packaging verified
- [ ] `games_placeholder_1` string renamed to a proper SoundMind key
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
