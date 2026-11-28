Fix all remaining FAIL and WARN items from `./scripts/test_gotmind_e2e.sh` for GotMind (`applications/gotmind`) and re-run the script until it exits 0 with 0 FAILs.

## 1. Strip Leaked AdServices Permissions (Manifest FAIL)
In `applications/gotmind/apps/mobile/src/main/AndroidManifest.xml`, add `tools:node="remove"` entries for:
- `android.permission.ACCESS_ADSERVICES_AD_ID`
- `android.permission.ACCESS_ADSERVICES_ATTRIBUTION`
  Also verify `<meta-data android:name="google_analytics_adid_collection_enabled" android:value="false" />` is set inside `<application>`.

## 2. Wire the Real Hosted Privacy Policy URL (URL FAIL)
Replace the placeholder `https://example.com/privacy-policy` in `applications/gotmind/features/settings/.../strings.xml` (or `apps/mobile`) with the real live GitHub/web URL for `applications/gotmind/Docs/Privacy_Policy.md`:
- Use `https://github.com/developerY/ProBase/blob/main/applications/gotmind/Docs/Privacy_Policy.md` (or ask/use the canonical `zoewave` / hosted URL if already defined in `Docs/PlayStore.md` or `Docs/Privacy_Policy.md`).
- Confirm the URL returns HTTP 200.

## 3. Implement the 6 Mandatory Unit Test Suites + Instrumentation Smoke Test (6 FAILs, 2 WARNs)
Delete the placeholder `applications/gotmind/apps/mobile/src/test/java/com/zoewave/probase/gotmind/apps/mobile/ExampleUnitTest.kt`, and write real, passing unit tests across the GotMind modules:
1. `BaseMemBloxEngineTest` (`features/memblox/src/test`): initial state, sequence/grid generation, valid vs. invalid input, power-ups, scoring, level progression, game-over, and reset.
2. `BaseMindWaveEngineTest` (`features/mindwave/src/test`): initial state, audio/pattern progression, valid/invalid responses, scoring, and game-over transitions.
3. `MemBloxViewModelTest` (`features/memblox/src/test`): UI state flow updates, event handling, deferred mid-game engine swaps, and analytics event dispatch (`game_start`, `power_up_used`, `game_over`, `engine_swapped`).
4. `MindWaveViewModelTest` (`features/mindwave/src/test`): UI state flow updates, event handling, and `mindwave_game_over` analytics dispatch.
5. `AppSettingsRepositoryTest` (`data/src/test`): default preference values, read/write round-trips, and safe fallback when corrupt/unknown enum strings are stored in DataStore.
6. `GotMindDatabaseTest` or `ScoreRepositoryTest` (`database/src/test` or `data/src/test`): score entity mapping, ordering/top-score queries across all three Hall of Fame score tables, and schema export verification.
7. Add a Compose UI / Navigation 3 smoke test under `applications/gotmind/apps/mobile/src/androidTest/` verifying app launch, navigation across Games / MemBlox / SoundMind / Leaderboard / Settings, and that the three placeholder game buttons remain disabled.

## 4. Fix Remaining Real Warnings
1. **Hardcoded dark surface:** In `applications/gotmind/apps/mobile/src/main/java/com/zoewave/probase/gotmind/mobile/MainActivity.kt` around line 238, replace `androidx.compose.ui.graphics.Color(0xFF1E1E1E).copy(alpha = 0.9f)` with `MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)` (or `surfaceVariant`/`surface`).
2. **Native debug symbols:** In `applications/gotmind/apps/mobile/build.gradle.kts` under `buildTypes { release { ... } }`, configure `ndk { debugSymbolLevel = "SYMBOL_TABLE" }` (or `"FULL"`) so native debug symbols are bundled into `mobile-release.aab`.

## 5. Patch 2 Minor False Positives in `scripts/test_gotmind_e2e.sh`
1. In Section 5B (`games_placeholder_1`) and Section 5C (`Color(0xFF0F0F0F)|Color(0xFF1E1E1E)`), exclude `Docs/` / `*.md` files so documentation mentions do not trigger warnings.
2. In Section 6 (`PRIV_URL`), update the URL extraction regex from `https://[^"'[:space:])]+` to `https://[^"'[:space:])<>]+` so XML `</string>` closing tags are not appended to the extracted URL.

## 6. Verification
Run `./scripts/test_gotmind_e2e.sh` and report the full scoreboard. Do not stop until `FAIL : 0` and all unit test suites execute and pass.