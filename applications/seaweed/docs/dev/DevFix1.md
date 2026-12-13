# Task: Fix All 6 E2E FAILs + Manifest Bloat & Release Hygiene for SeaWeed

Fix ONLY the concrete failures and release blockers from the latest `./scripts/test_seaweed_e2e.sh` run, then re-run `./scripts/test_seaweed_e2e.sh` until `FAIL : 0`.

## 1. Fix Shared `:features:ai` Failures (`SW-001`, `SW-002`, Broken Test)
1. **Remove retired `gemini-1.5-*` models:**
   - `features/ai/vision/.../FinancialAdvisorEngine.kt:30`: replace `"gemini-1.5-flash"` with `"gemini-3.8-flash"`.
   - `features/ai/vision/.../ReceiptOrchestrator.kt:34`: replace `"gemini-1.5-flash"` default log string with `"gemini-3.8-flash"`.
   - `features/ai/vision/.../SmartReceiptScanner.kt:31`: replace `"gemini-1.5-flash"` with `"gemini-3.8-flash"`.
   - `features/ai/configuration/.../AiConfigurationViewModel.kt:80`: remove `"gemini-1.5-flash"` and `"gemini-1.5-pro"` from the fallback list (use `"gemini-3.8-flash"`, `"gemini-flash-lite-latest"`, `"gemma-4-26b-a4b-it"`, `"gemma-4-31b-it"`).
   - Also replace `"gemini-2.5-*"` in `AiConfigurationCard.kt` and `AiDebugViewModel.kt` with `"gemini-3.8-flash"` / `"gemini-flash-lite-latest"` so `SW-001` passes cleanly across all apps.
2. **Move BYOK API keys out of URL query strings (`SW-002`):**
   - In `CloudCaptureEngineImpl.kt:115`, `ByokAiProvider.kt:76`, and `GemmaRestFallbackProvider.kt:180`, remove `?key=$apiKey` from the URL and attach `x-goog-api-key` as an HTTP request header instead.
3. **Fix broken unit test in `:features:ai:configuration`:**
   - Update `AiConfigurationViewModelTest.kt` to remove obsolete `AiModelDownloadWorker` references and pass a fake/mock `LocalModelAssetManager` instead of `Context`.
   - Verify `./gradlew :features:ai:configuration:testDebugUnitTest` passes.

## 2. Fix SeaWeed Privacy Link, Orphaned Module & Release Blockers
1. **In-App Privacy Policy URL:** Add a clickable "Privacy Policy" item in SeaWeed Settings (`SettingsUiRoute.kt`) opening the hosted HTTPS URL for `applications/seaweed/docs/legal/PrivacyPolicy.md` (matching the exact GitHub/hosted URL).
2. **Delete Orphaned Module Directory:** Since `:applications:seaweed:features:affordability` is already removed from `settings.gradle.kts`, delete the leftover `applications/seaweed/features/affordability/` directory.
3. **Remove PII Log & Finish Envelope Delete:**
   - Remove or route through `PipelineGearLogger` the `Log.d("AddTransactionVM", "Pipeline Result: ${output.finalInterpretation}")` line in `AddTransactionViewModel.kt:253`. - Implement the `// TODO: Implement delete in repository` handler in `EnvelopeViewModel.kt:71`. - Switch `collectAsState()` to `collectAsStateWithLifecycle()` in `SmartReceiptScreen.kt:38`, `CashFlowScreen.kt:59`, and `EnvelopeManagementUiRoute.kt:44`. 4. **Audit & Strip Leaked Manifest Dependencies (Stripe, Health, NFC, `FOREGROUND_SERVICE_DATA_SYNC`, `ai_model_pack`):** - Inspect why `com.stripe.android.*`, `androidx.health.*`, `android.permission.NFC`, `FOREGROUND_SERVICE_DATA_SYNC`, and `ai_model_pack` are merging into `applications/seaweed/apps/mobile`. - Remove unused dependencies from `applications/seaweed/apps/mobile/build.gradle.kts` (and `assetPacks` if `ai_model_pack` is unused by SeaWeed). Only use `tools:node="remove"` if a required shared module forces a transitive permission SeaWeed never calls. 5. **R8 Serialization Keep Rule & Native Debug Symbols:** - Confirm `applications/seaweed/apps/mobile/proguard-rules.pro` keeps `@kotlinx.serialization.Serializable` `Companion` and `$$serializer` classes for `com.zoewave.probase.seaweed.model.**`.
   - Add `ndk { debugSymbolLevel = "SYMBOL_TABLE" }` to the `release` build type in `applications/seaweed/apps/mobile/build.gradle.kts`.

## 3. Patch Two False Positives in `scripts/test_seaweed_e2e.sh`
1. In `SW-001`, filter `grep -E '^[^:]+\.kt:'` (instead of `grep -E '\.kt:'`) so markdown docs mentioning `PlaceholderRouter.kt:41` never trigger a `.kt` failure.
2. When building `AI_TEST_TASKS`, skip `features/ai/model_pack` (asset-pack module with no unit test task) and skip any `applications/seaweed` directory not present in `settings.gradle.kts`.
3. Update Section 5B optional warnings for `ManifestHmacGenerator` and `PurgeExpiredEvidenceWorker` to `info` since both were intentionally cut for Alpha (`ALPHA-001` / `ALPHA-017`).

## 4. Verification
Run `./scripts/test_seaweed_e2e.sh` and paste the complete final scoreboard confirming **`FAIL : 0`** and verify the Section 10 manifest snapshot no longer contains Stripe, Health, NFC, or unneeded `FOREGROUND_SERVICE_DATA_SYNC`.