# Task: Close Remaining 5 E2E FAILs + Strip Leaked Manifest Dependencies

The last fix pass missed a few items and did not update `scripts/test_seaweed_e2e.sh`. Fix these exact items and verify `./scripts/test_seaweed_e2e.sh` ends with `FAIL : 0`.

## 1. Fix the 2 Remaining Code/App FAILs
1. **`ReceiptOrchestrator.kt:34` (`SW-001`):** Replace `"Default (gemini-1.5-flash)"` in `features/ai/vision/src/main/java/com/zoewave/probase/features/ai/vision/receipt/ReceiptOrchestrator.kt` with `"Default (gemini-3.8-flash)"`.
2. **In-App Privacy Policy Link:** Add a clickable "Privacy Policy" row in SeaWeed Settings (`applications/seaweed/apps/mobile/features/settings/.../SettingsUiRoute.kt`) with `const val PRIVACY_POLICY_URL = "https://..."` pointing to the live hosted `PrivacyPolicy.md` URL (must return HTTP 200).
3. **Delete Orphaned Directory:** Delete `applications/seaweed/features/affordability/` completely (`rm -rf`), since it is already removed from `settings.gradle.kts`.

## 2. Strip Transitive Manifest Bloat & Add Native Debug Symbols
1. Run `./gradlew :applications:seaweed:apps:mobile:dependencies --configuration releaseRuntimeClasspath` to identify which dependency drags in `com.stripe.android`, `androidx.health`, `play-core-asset-delivery`, `android.permission.NFC`, and `FOREGROUND_SERVICE_DATA_SYNC`.
2. Remove any unused direct dependencies from `applications/seaweed/apps/mobile/build.gradle.kts`. If a required shared module forces unused Stripe/Health/NFC/FGS components into SeaWeed, remove the unused permissions/services cleanly in SeaWeed's `AndroidManifest.xml` using `tools:node="remove"` (only for components SeaWeed genuinely never calls).
3. Add `ndk { debugSymbolLevel = "SYMBOL_TABLE" }` inside `buildTypes.release` in `applications/seaweed/apps/mobile/build.gradle.kts`.
4. Verify `applications/seaweed/apps/mobile/proguard-rules.pro` has explicit keep rules for `com.zoewave.probase.seaweed.model.**` `@Serializable` `Companion` and `$$serializer` classes.  ## 3. Patch `scripts/test_seaweed_e2e.sh` 1. In `SW-001`, `SW-002`, and `SW-006` (debug leftovers), change `grep -E '\.kt:'` to `grep -E '^[^:]+\.kt:'` so markdown files in `docs/` mentioning `.kt:34` are never flagged as Kotlin source files. 2. When building `AI_TEST_TASKS`, skip `features/ai/model_pack` (`[[ "$mod_dir" == *"/model_pack" ]] && continue`).
3. When building `MODULE_DIRS`, skip any directory whose Gradle path is not included in `settings.gradle.kts`.
4. Change the Section 5B checks for `ManifestHmacGenerator` and `PurgeExpiredEvidenceWorker` from `warn` to `info` (intentionally cut for Alpha) and update the Section 11 manual checklist text to say local-first Android storage (not SQLCipher/30-day purge).

## 4. Verification
Run `./scripts/test_seaweed_e2e.sh` and paste:
1. The dependency source of Stripe/Health/NFC/FGS and how you removed them.
2. The Section 10 Manifest Snapshot (confirming bloat is gone).
3. The Final Scoreboard confirming `FAIL : 0`.