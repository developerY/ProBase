# GotMind — Master Production & Architecture Guide

**Application ID:** `com.zoewave.probase.gotmind`  
**Root Path:** `applications/gotmind/`  
**Current Version:** `versionCode 8` / `versionName 0.0.8`  
**Target Platform:** Android 14+ (`minSdk 34`, `targetSdk 37`, Java 17, Kotlin 2.x)

---

## 1. Executive Summary & Product Architecture

GotMind is a modular, local-first Android application structured around **three main pillars**:

```
                              ┌────────────────────────┐
                              │  GotMind Home Hub      │
                              │ (GotMindFrontPageScreen)│
                              └───────────┬────────────┘
                                          │
                  ┌───────────────────────┴───────────────────────┐
                  ▼                                               ▼
      ┌───────────────────────┐                       ┌───────────────────────┐
      │   Games Pillar        │                       │ Mental Wellness (Zen) │
      │ (High-Energy Theme)   │                       │  (Calm Serene Theme)  │
      ├───────────────────────┤                       ├───────────────────────┤
      │ • MemBlox             │                       │ • Guided Meditations  │
      │ • SoundMind (MindWave)│                       │ • Breathing Exercises │
      │ • GotMind Classic     │                       │ • Mindfulness Grounding│
      │ • Hall of Fame        │                       │ • Soundscapes Engine  │
      │ • NeuroLogic (Soon)   │                       │ • Quiet Time Timer    │
      │ • PulseCheck (Soon)   │                       │ • Personal Zen Progress│
      └───────────────────────┘                       └───────────────────────┘
```

1. **Home Hub (Front Page):**
   - Initial launch screen (`GotMindRoute.Home` / `GotMindFrontPageScreen`).
   - Features a Happy Green brand badge (`#16A34A`), dual-pillar action cards, overview card ("Two Complementary Ways"), and footer.
   - Top-left Home navigation icon button (`Icons.Default.Home`) appears on main hub pages (**Games**, **Calm**, **Settings**) to return to the Front Page.

2. **Games Pillar (`features/games`, `features/memblox`, `features/mindwave`, `features/leaderboard`):**
   - Playable games: **MemBlox** (gravity-descent block memory) and **SoundMind** (audio-visual pattern mastery).
   - Leaderboard & Hall of Fame score persistence across sessions.
   - High-energy Orange & Yellow theme palette (`#FFB74D` / `#E65100`).
   - Coming-soon placeholder cards: **GotMind Classic**, **NeuroLogic**, **PulseCheck**.

3. **Mental Wellness / Zen Pillar (`features/calm`):**
   - 100% local-first, offline mental wellness modules: Guided Meditations, Interactive Breathing, Mindfulness Grounding, Real-time Procedural Audio Engine (`ZenAudioEngine`), Quiet Time Timer, and Personal Zen Progress tracking.
   - Serene Blue & Purple theme palette (`#6366F1` / `#4338CA`).

---

## 2. Technical Stack & Standards

- **Navigation 3:** Strict Navigation 3 (`androidx.navigation3`) routing via type-safe `@Serializable` `GotMindRoute` values managed by `NavDisplay` and `rememberSaveableStateHolderNavEntryDecorator`.
- **Room 3 Database:** `GotMindDatabase` (`version = 1`, `exportSchema = true`, 6 managed entity tables: `scores`, `memblox_scores`, `mindwave_scores`, `saved_sound_mixes`, `favorite_exercises`, `session_records`). Zero `fallbackToDestructiveMigration()` calls.
- **Hilt Dependency Injection:** Modular Hilt bindings (`@HiltViewModel`, `@Inject`, `@Module`, `@InstallIn`).
- **DataStore Preferences:** `AppSettingsRepository` handling theme settings, game options, and zen statistics. Every enum `.valueOf(...)` parse is guarded by `runCatching { ... }.getOrDefault(...)` to eliminate corrupt preference crash risks.
- **Theme & Light/Dark Compliance:** Full Material 3 support with Happy Green primary brand defaults (`Color(0xFF16A34A)` in Light, `Color(0xFF4ADE80)` in Dark). Zero hardcoded dark surface colors.
- **Procedural Audio Engine:** `ZenAudioEngine` synthesizes ocean waves, rainfall, stream, forest breeze, crickets, and singing-bowl chimes in real-time PCM without external media assets or service permissions. Audio tracks cleanly release in `onCleared()`.
- **16 KB Page-Size Compliance:** Native `.so` packaging configured with `useLegacyPackaging = false` under AGP convention plugins for Android 15+ 16 KB ELF alignment.

---

## 3. Directory & Module Structure

```
applications/gotmind/
├── analytics/         # Firebase Analytics & Crashlytics helper bindings
├── apps/mobile/       # Android application module (MainActivity, GotMindApp, themes)
├── data/              # Repositories (AppSettingsRepository, ZenCatalog) & DataStore DI
├── database/          # Room 3 GotMindDatabase, DAOs, Entities, and JSON schemas
├── features/
│   ├── calm/          # Mental Wellness / Zen screens, audio engine, ViewModel
│   ├── games/         # Games Hub screen & layout
│   ├── leaderboard/   # Hall of Fame leaderboard UI
│   ├── memblox/       # MemBlox game engine, ViewModel, Compose UI
│   ├── mindwave/      # SoundMind / MindWave game engine, ViewModel, Compose UI
│   └── settings/      # Settings screen, preferences controls, About section
├── model/             # Shared domain models & GotMindRoute definitions
├── Docs/              # Production & Play Store documentation
└── scripts/           # test_gotmind_e2e.sh verification suite
```

---

## 4. Automated Verification & Testing

GotMind includes a comprehensive automated test suite verified by `scripts/test_gotmind_e2e.sh`:

```sh
# Run full End-to-End verification & build suite
./scripts/test_gotmind_e2e.sh

# Run offline fast audit mode
./scripts/test_gotmind_e2e.sh --fast --offline
```

### Key Automated Verification Checks:
- **Unit Test Scoreboard:** 47 automated unit tests passing across 15 test suites (0 failures, 0 errors, 0 skipped).
- **Manifest Audit:** Verified package `com.zoewave.probase.gotmind`, `minSdk=34`, `targetSdk=37`, non-debuggable release build, cleartext HTTP disabled, zero leaked/banned permissions.
- **R8 Mapping Verification:** Release AAB compiled with R8 shrinking; symbols for ViewModel, AudioEngine, Database, and Nav3 routes verified in `mapping.txt`.
- **16 KB Page-Size Alignment:** All native `.so` binaries verified with `p_align >= 16384`.

---

## 5. Play Console & Release Pre-Flight Checklist

1. **Manual Android Studio Signing:** Sign release AAB (`applications/gotmind/apps/mobile/release/mobile-release.aab`) with `GotMind.jks` key alias `gotmind`.
2. **Version Code:** Ensure `versionCode` (8) is higher than any prior track upload.
3. **Play Console Data Safety:** Verify local-first storage declarations, `AD_ID` removal, Firebase Crashlytics & Analytics disclosures, and Health Apps declaration (general wellness, no medical claims).
4. **Dev Device Fresh Install:** Run `adb shell pm clear com.zoewave.probase.gotmind` on test devices prior to fresh installation.
