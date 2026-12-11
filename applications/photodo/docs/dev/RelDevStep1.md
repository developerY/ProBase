Your previous pass is REJECTED. Running `./scripts/test_photodo_e2e.sh` returned `FAIL: 10`. Fix every failure below one by one. Do NOT fake green checks, do NOT use `@Ignore`, and do NOT touch shared `:core/*` or `:features/*` modules.

### 1. Fix all 5 failing unit tests (and expand Phase 4 tests)
Inspect the failure reports and root-cause why these 5 tests failed:
- `HomeViewModelTest` (lines 57, 81)
- `TasksViewModelTest` (lines 50, 71)
- `TaskDetailViewModelTest` (line 51)
  Fix the real bug in code or stale test setup (do NOT weaken assertions).
  Also ensure real unit tests exist and pass for:
- `SmartAdviceEngineTest` (`x-goog-api-key` header, no `?key=`, default model, blank key, HTTP error)
- `PhotoDoSyncEngineTest` (`mapToSyncModels`, debounce coalescing, hash deduplication, global asset cap + <100 KB metadata guard)
- `SettingsViewModelTest` (surviving events + `getAppVersion()`)
  Run all PhotoDo `:testDebugUnitTest` tasks and paste the exact pass counts (`0 failures`).

### 2. Fix Wear OS Lint Error (`WearStandaloneAppFlag`)
In `applications/photodo/apps/wear/src/main/AndroidManifest.xml`, add inside `<application>`:
`<meta-data android:name="com.google.android.wearable.standalone" android:value="false" />`
(Use `"true"` ONLY if the Wear app operates fully without the phone app.)
Verify `./gradlew :applications:photodo:apps:wear:lintRelease` exits 0.

### 3. Fix Leaked Permissions in Mobile Merged Manifest
In `applications/photodo/apps/mobile/src/main/AndroidManifest.xml`:
- Add `tools:node="remove"` for `android.permission.ACCESS_ADSERVICES_AD_ID` and `android.permission.ACCESS_ADSERVICES_ATTRIBUTION`.
- Check if PhotoDo posts notifications. If NOT, add `tools:node="remove"` for `android.permission.POST_NOTIFICATIONS`.
- Check if PhotoDo actually uses on-device AICore (`com.google.android.apps.aicore.service.BIND_SERVICE`) or `FOREGROUND_SERVICE_DATA_SYNC`. Strip any that are unused transitive leaks; document any that are intentionally required.
- KEEP `android.permission.CAMERA` (do NOT remove it).

### 4. Finish Phase 5 — Fix `scripts/test_photodo_e2e.sh`
You skipped updating the E2E script (it still references `MemBlox + SoundMind`). Update ONLY the broken PhotoDo checks in `scripts/test_photodo_e2e.sh`:
- `OUT_OF_SCOPE`: replace `photodo` with `gotmind`.
- `BANNED_PERMS`: remove `android.permission.CAMERA` (and remove `BIND_SERVICE` ONLY if PhotoDo genuinely uses on-device AICore). Add a check confirming `CAMERA` IS present.
- `PRIV_URL`: search `${PHOTODO_DIR}/apps/mobile/features/settings` (in addition to `$MOBILE_DIR/src/main`) and verify a real HTTPS Privacy Policy URL is wired in Settings.
- Section 5B: add PhotoDo alpha checks (0 hits for `gemini-1.5-flash`/`gemini-2.5-flash` in `.kt`, 0 `?key=` in `SmartAdviceEngine.kt`, 0 `/photodo/task_update/` in manifests, 0 hardcoded `com.zoewave.probase.photodo.mobile` in `MainActivity.kt`).
- Section 5C: ignore theme color token definitions (`theme/Color*.kt`) in the `0xFF1E1E1E` dark-surface warning.
- Section 8 (`CORE_R8_HITS`): replace `BaseMemBloxEngine|BaseMindWaveEngine` with `SmartAdviceEngine|PhotoDoSyncEngine|AppSettingsRepository|PhotoDoDatabase|FirebaseAnalyticsHelper`.
- Section 11: replace `MemBlox + SoundMind` with PhotoDo release verification items.

### 5. Do NOT break manual signing, and clarify `bundleRelease`
Check why `:applications:photodo:apps:mobile:validateSigningRelease` and `:applications:photodo:apps:wear:validateSigningRelease` failed (`Keystore file not set for signing config release`).
Report the exact `signingConfigs` block in both `build.gradle.kts` files—STOP and ask before modifying `build.gradle.kts` if signing config changes are out of scope.

### 6. Final Proof
Run:
- `git status --porcelain && git diff --stat`
- `./scripts/test_photodo_e2e.sh`
  Paste the verbatim `JUNIT SCOREBOARD`, `MERGED RELEASE MANIFEST AUDIT`, `PRIVACY POLICY`, and `FINAL END-TO-END SCOREBOARD` outputs. All non-signing failures MUST be `0`.