# Surgical Fix: Compile `SettingsUiRoute.kt` + Skip `model_pack` in E2E Script

Fix ONLY these 3 items. Do not touch any other files.

1. **Fix `applications/seaweed/apps/mobile/features/settings/src/main/java/com/zoewave/probase/seaweed/mobile/settings/ui/SettingsUiRoute.kt`:**
   - Read lines 60–85 and lines 160–190 first.
   - Move `private const val PRIVACY_POLICY_URL = "https://zoewave.com/seaweed/privacy_policy.html"` to the top of the file (below `import`s, NOT below `@Composable`).
   - On line ~174, fix the Privacy Policy click handler to cleanly launch the browser using `LocalContext.current`:
     ```kotlin
     val uriHandler = LocalUriHandler.current
     // inside onClick:
     uriHandler.openUri(PRIVACY_POLICY_URL)
     ```
     (Using `LocalUriHandler.current.openUri(...)` avoids raw `Intent`/`startActivity` issues completely.)

2. **Fix `scripts/test_seaweed_e2e.sh`:**
   - In the `AI_TEST_TASKS` loop, add `[[ "$mod_dir" == *"/model_pack" ]] && continue` so `:features:ai:model_pack:testDebugUnitTest` is skipped.
   - Before running `bundleRelease` (inside `if [[ "$RUN_GRADLE" -eq 1 ]]`), delete any stale `.aab` under `$MOBILE_DIR/build/outputs/bundle/release/` so Section 8 can never audit an old bundle if `bundleRelease` fails.
   - Fix the `"local-first local-first"` duplicate word in Section 11.

3. **Verify Before Responding (MANDATORY):**
   Run:
   ```bash
   ./gradlew :applications:seaweed:apps:mobile:features:settings:compileDebugKotlin
   ./scripts/test_seaweed_e2e.sh
   ```
   Do NOT respond until `compileDebugKotlin` succeeds and `./scripts/test_seaweed_e2e.sh` prints **`FAIL : 0`**. Paste the Final Scoreboard and Section 8 AAB summary.