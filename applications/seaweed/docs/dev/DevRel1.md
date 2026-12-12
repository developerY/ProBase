Copy and paste the prompt below directly into your AI coding agent. It locks all five alpha fork decisions upfront (to prevent the coder from guessing or fighting Room 3 + legacy SQLCipher), covers every single `ALPHA-XXX` item in `AlphaPunchdown.md`, and forces the agent to stop and prove real Gradle/grep results at eight strict checkpoints before moving on.

*(If you want to flip any of the five locked scope decisions—such as keeping Pocket Money in alpha or attempting SQLCipher—edit the **Locked Alpha Decisions** block at the top before pasting.)*

```markdown
# Task: Execute Full SeaWeed Alpha Punchdown List (Strict Phased Plan with Mandatory Checkpoints)

You are executing every item in `AlphaPunchdown.md` for `applications/seaweed` (mobile + wear) to produce a clean, honest, tested **0.1.0-alpha01** release candidate.

---

## 🔒 LOCKED ALPHA DECISIONS (DO NOT DEVIATE OR GUESS)

All fork decisions in `AlphaPunchdown.md` are **pre-decided** as follows:
1. **`ALPHA-001` & `ALPHA-017` (Gear 8 DAO / 30-Day Purge):** **CUT FOR ALPHA (Option 1 / Option B).** Delete `PurgeExpiredEvidenceWorker.kt`, `FinancialDocumentDao.kt`, and `database/.../finance/Entities.kt`, and remove all 30-day purge claims from docs, Store copy, and UI badges.
2. **`ALPHA-012` (SQLCipher):** **HONEST LOCAL STORAGE FOR ALPHA (Option B).** Remove unused `net.zetetic:android-database-sqlcipher:4.5.4` from `data/build.gradle.kts` (incompatible with Room 3 `SQLiteDriver` and 16 KB alignment). Rewrite all docs, Store copy, and legal text to state standard Android file-based encrypted local storage (not SQLCipher).
3. **`ALPHA-030` (Room Envelopes):** **IMPLEMENT NOW.** Replace `InMemoryEnvelopeRepository` with Room persistence and explicit migration.
4. **`ALPHA-032` (Wear OS):** **STANDALONE FOR ALPHA (Option B).** Seed default categories/bills on Wear first run; remove "synced from your phone" claims from README and Store copy.
5. **`ALPHA-071` (Pocket Money):** **DEFER TO ALPHA 2.** Keep existing pure calculator + unit tests intact, do NOT build Pocket Money UI/DB yet, and explicitly remove Pocket Money from alpha release messaging.
6. **`ALPHA-034` (Currency):** **HONOR `UserSettings.currency` OR DECLARE US-ONLY ALPHA.** Default to honoring `UserSettings.currency` via `CurrencyUtils` everywhere; if `UserSettings.currency` is unused in Settings UI, remove the dead field and declare US-only (`USD`) in `Store.md`.

---

## 🚨 NON-NEGOTIABLE GUARDRAILS (VIOLATION = IMMEDIATE REJECTION)

1. **ONE PHASE PER TURN — STOP AT EVERY CHECKPOINT.** Never start Phase N+1 until you have printed all required command outputs for Phase N and the user replies `"Proceed to Phase N+1"`.
2. **NO IMPLEMENTATION THEATER.** Never hardcode `= true` to simulate math, never log work the code does not actually perform (e.g., logging SQLCipher/HMAC when saving a plain `Transaction`), and never write vacuous tests asserting hardcoded constants.
3. **DO NOT TOUCH SIBLING APPS.** Never modify files under `applications/kocolor`, `applications/photodo`, `applications/goswift`, or `applications/ashbike`. Only touch `applications/seaweed` (and `settings.gradle.kts` / `gradle/libs.versions.toml` strictly where required for SeaWeed module/dependency cleanup).
4. **NO DESTRUCTIVE ROOM MIGRATIONS.** Never call `fallbackToDestructiveMigration()` in production code. Every schema change MUST bump the Room version and register an explicit `Migration(old, new)`.
5. **ZERO FLOATING-POINT MONEY MATH.** Do not introduce `Double` or `Float` for money math (`* 100`, `/ 100.0`, `.toDouble()`). Use `Long` minor units and scale-aware `BigDecimal` / `CurrencyUtils`.
6. **NO SILENT FAILURES OR IGNORED TESTS.** Never add `@Ignore` to make tests pass, never set `abortOnError = false`, and never baseline away new `HardcodedText` or `Error` lint issues.
7. **NEVER GUESS PATHS OR SIGNATURES.** Inspect the actual files in Phase 0 first.

---

## PHASE 0: Read-Only Discovery (DO NOT EDIT ANY FILES)

Inspect the repository and report exact facts for:
1. `SeaweedDatabase.kt` path, package, current `@Database` version, and registered entities.
2. `DatabaseModule.kt`, `data/build.gradle.kts`, and `database/build.gradle.kts`.
3. Every module included in `settings.gradle.kts` under `:applications:seaweed:*`.
4. Whether stale July AABs (`apps/mobile/release/*.aab`, `apps/wear/release/*.aab`) or the 64 MB `apps/wear/release/mapping.txt` exist and are tracked in `git ls-files`.
5. Current `versionCode` and `versionName` for `:applications:seaweed:apps:mobile` and `:applications:seaweed:apps:wear`.
6. Exact file paths for `AppCheckInitializer.kt` (or wherever App Check is initialized) and `PipelineGearLogger.kt`.

### 🛑 CHECKPOINT 0 (STOP HERE)
Print a compact Markdown table with items 1–6 above.
Run `git status --short` to prove zero files were modified.
Write: **"Phase 0 complete. Ready for approval to start Phase 1."** and STOP.

---

## PHASE 1: P0 Build Gate, Dead Code & Stale Artifact Removal (`ALPHA-001`, `ALPHA-012` dep, `ALPHA-017` code, `ALPHA-031`)

Execute ONLY these deletions and build fixes:

1. **`ALPHA-001` & `ALPHA-017` (Unblock DI & Cut Unwired Gear 8 / Purge):**
   * Delete `PurgeExpiredEvidenceWorker.kt`, `database/.../finance/FinancialDocumentDao.kt`, and `database/.../finance/Entities.kt` (and any dead imports referencing them).
   * Remove any dead UI badge text claiming "30-day evidence purge" in the review/capture screens.
2. **`ALPHA-012` (Remove Unused Legacy SQLCipher Dependency):**
   * Remove `net.zetetic:android-database-sqlcipher:4.5.4` from `applications/seaweed/data/build.gradle.kts` (and any unused SQLCipher imports).
3. **`ALPHA-031` (Delete Dead Modules & Unreachable Code):**
   * Delete empty directory `applications/seaweed/apps/mobile/features/documentcapture/`.
   * Delete empty module `applications/seaweed/features/main/`, remove its `include(...)` from `settings.gradle.kts`, and remove its dependency lines from mobile and wear `build.gradle.kts`.
   * Delete zero-code module `applications/seaweed/apps/mobile/features/smartcamera/` (and its `settings.gradle.kts` include + dependency lines).
   * Delete placeholder `applications/seaweed/apps/mobile/features/review/` (including `DocumentReviewScreen.kt`) and its `settings.gradle.kts` include + dependency lines.
   * Delete unused `ManifestHmacGenerator.kt` and unused `TinkStreamingFileEncryptor.decryptStream()` (plus any tests that only tested deleted dead code).
   * Remove commented-out SmartCamera/Affordability nav blocks in `SeaweedDestination.kt`, `seaweedNavEntryProvider.kt`, and `HomeUiRoute.kt`. If `:features:affordability` is unreachable from nav, remove its dependency from mobile `build.gradle.kts` (or document if kept reachable).
4. **Remove Stale Binary Artifacts:**
   * Remove stale July `.aab` files and `apps/wear/release/mapping.txt` from the working tree (and untrack if tracked via `git rm`—do not leave 64 MB mapping files in git).

### 🛑 CHECKPOINT 1 (STOP HERE)
Run ALL THREE build commands and paste their exact PASS/FAIL results:
```bash
./gradlew :applications:seaweed:apps:mobile:assembleDebug
./gradlew :applications:seaweed:apps:wear:assembleDebug
./gradlew :applications:seaweed:apps:mobile:assembleRelease
```
Also verify `grep -rn "sqlcipher" applications/seaweed` returns 0 matches in `.gradle.kts` / `.kt` files.
Write: **"Phase 1 complete (P0 build gate green). Ready for approval to start Phase 2."** and STOP.

---

## PHASE 2: P1 Security, Privacy, Debug Gates & ProGuard/Log Hygiene (`ALPHA-010`, `ALPHA-011`, `ALPHA-013`, `ALPHA-019`, `ALPHA-051` ProGuard, `ALPHA-052`)

1. **`ALPHA-010` (Home Top Bar Test Data Button):**
   * In `HomeUiRoute.kt` and `HomeViewModel.kt`, completely remove `AddRandomTransaction` from release builds (either delete it or gate UI + action strictly behind `BuildConfig.DEBUG`).
2. **`ALPHA-011` (Settings Developer Options + Clear Data):**
   * In `SettingsUiRoute.kt` and `SettingsViewModel.kt`, show the Developer Options ("Generate test data") section **ONLY** when `BuildConfig.DEBUG` is true.
   * Inside that debug-only section, add a **"Clear all local data"** button with a destructive confirmation dialog that clears all Room tables + DataStore flags and restores fresh-install defaults.
3. **`ALPHA-013` (Backup & Data-Extraction Rules):**
   * Update `apps/mobile/src/main/res/xml/backup_rules.xml` and `apps/mobile/src/main/res/xml/data_extraction_rules.xml`.
   * Explicitly `<exclude>` for BOTH `cloud-backup` and `device-transfer`:
     * `domain="database" path="."` (all Room DB files)
     * `domain="file" path="evidence_images"` (encrypted receipt images)
     * `domain="sharedpref" path="finance_crypto_prefs.xml"` (Tink keyset prefs)
     * Any AI consent / crypto DataStore files under `domain="file" path="datastore"`
   * Verify `AndroidManifest.xml` references both XML files (or sets `android:allowBackup="false"` if no backup is desired).
4. **`ALPHA-019` (Fix Evidence File Collision & Plaintext Temp Files):**
   * In `DocumentPipelineOrchestrator.kt` and `TinkStreamingFileEncryptor.kt`:
     * Name encrypted outputs per document: `${documentId}_raw_page_${pageNumber}.enc` and `${documentId}_clean_page_${pageNumber}.enc` (never fixed `raw_display_page_1.enc`).
     * Encrypt directly from an in-memory `ByteArrayInputStream` (do NOT write unencrypted receipt bytes to `cacheDir`). If any temp file is unavoidable, overwrite/delete it in a `finally` block.
     * Check `renameTo` result (or use `Files.move(..., StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)`) and throw an `IOException` on failure.
   * Write a unit test `EvidenceFileEncryptionTest.kt` proving two scans produce two distinct `.enc` pairs and leave zero plaintext temp files in `cacheDir`.
5. **`ALPHA-051` (ProGuard Cleanup) & `ALPHA-052` (Logging & App Check Hygiene):**
   * In `apps/mobile/proguard-rules.pro`: remove copy-paste `com.zoewave.probase.kocolor.**` keep rules and remove unused SQLCipher rules (keep kotlinx-serialization, Tink, and Navigation 3 rules).
   * Wire `PipelineGearLogger.isDebugEnabled = BuildConfig.DEBUG` in `SeaweedApp.onCreate()`.
   * Audit `AddTransactionViewModel.kt` and all `applications/seaweed` main sources: strip or gate behind `BuildConfig.DEBUG` every `Log.d/i/w/e` call that prints amounts, merchant names, receipt OCR text, or raw AI responses.
   * Verify `AppCheckInitializer` strictly gates `DebugAppCheckProviderFactory` behind `BuildConfig.DEBUG` and uses `PlayIntegrityAppCheckProviderFactory` in release.

### 🛑 CHECKPOINT 2 (STOP HERE)
Run and paste exact output:
```bash
./gradlew :applications:seaweed:data:testDebugUnitTest --tests "*EvidenceFileEncryptionTest*"
./gradlew :applications:seaweed:apps:mobile:assembleRelease
```
Also run and paste:
```bash
grep -rn "kocolor" applications/seaweed/apps/mobile/proguard-rules.pro || echo "CLEAN"
grep -rn "AddRandomTransaction" applications/seaweed/apps/mobile/features/home/src/main || echo "CLEAN"
```
Write: **"Phase 2 complete (security, backup rules, evidence files, debug gates verified). Ready for approval to start Phase 3."** and STOP.

---

## PHASE 3: P1 Core Data Integrity — Categories, Transactions, Analytics & Real Reconciliation (`ALPHA-014`, `ALPHA-015`, `ALPHA-016`, `ALPHA-018`)

1. **`ALPHA-014` (Fix Category Add / Delete / Combine):**
   * Update `CategoryGridRoute.kt` and `HomeViewModel.kt` so `DeleteCategory` and `CombineCategories` pass `CategoryOverview.id` (NEVER `.name`).
   * **Delete:** In a single Room `@Transaction`, delete transactions matching `categoryId`, delete the budget for `categoryId`, and delete the `CategoryEntity`. Ensure UI asks for confirmation before deleting.
   * **Combine (`fromId -> toId`):** In a single Room `@Transaction`, move all transactions from `fromId` to `toId`, merge budget limits (`toBudget.limit + fromBudget.limit`), delete `fromBudget`, and delete `fromId`'s `CategoryEntity`.
   * **Add:** Wire `AddCategory` to insert a real `CategoryEntity` with a generated UUID via `CategoryRepository`.
2. **`ALPHA-015` (Resolve Category Names to Real IDs on Save):**
   * In `AddTransactionViewModel.kt` and `SmartReceiptViewModel.kt`:
     * Never save raw category names or fake `"general_id"` as `TransactionEntity.categoryId`.
     * Resolve via `CategoryRepository.getCategoryByName(...)` (case-insensitive). On miss, either match the real default "Other"/"General" `CategoryEntity.id` from DB or create and persist the `CategoryEntity` first before saving the transaction.
3. **`ALPHA-016` (Fix Analytics Year-Boundary Grouping):**
   * In `AnalyticsViewModel.kt`:
     * Group weekly trends by `(weekBasedYear, weekOfWeekBasedYear)` using `IsoFields.WEEK_BASED_YEAR` and `IsoFields.WEEK_OF_WEEK_BASED_YEAR`.
     * Group monthly trends by `java.time.YearMonth`.
     * Format labels unambiguously (e.g., `"Dec '25"`, `"Jan '26"`) and sort chronologically by year + period.
4. **`ALPHA-018` (Stop Faking Reconciliation & Persistence Logs):**
   * In `DocumentPipelineOrchestrator.kt`: remove the hardcoded `receiptTotalReconciled = true` simulation. Invoke the real `ArithmeticReconciler` and pass its real `ArithmeticValidationSummary` into `DeterministicConfidenceGate`. Receipts whose line items do not reconcile MUST NOT auto-lock as `VERIFIED_FINAL`—they must land in `NEEDS_USER_REVIEW_DRAFT` (`reviewRequired = true`).
   * In `AddTransactionViewModel.kt`:
     * Delete the fake log claiming `"Generated 4 HMAC digests; committed to SQLCipher DB"`. Log accurately that a local `Transaction` was committed.
     * Replace `amountMinor / 100.0` with scale-aware conversion (`BigDecimal.valueOf(amountMinor, currencyScale)`) so 0-decimal (JPY) and 3-decimal (KWD) currencies are exact.

### 🛑 CHECKPOINT 3 (STOP HERE)
Write/update unit tests covering:
- `AnalyticsViewModel` grouping across Dec 2025 -> Jan 2026 (both weekly and monthly).
- `DocumentPipelineOrchestrator` / `ArithmeticReconciler` rejecting mismatched line-item totals into review instead of `VERIFIED_FINAL`.
- Scale-aware `CurrencyAmount` formatting for `USD` (scale 2), `JPY` (scale 0), and `KWD` (scale 3).

Run and paste exact output:
```bash
./gradlew :applications:seaweed:model:testDebugUnitTest :applications:seaweed:data:testDebugUnitTest :applications:seaweed:apps:mobile:testDebugUnitTest
./gradlew :applications:seaweed:apps:mobile:assembleDebug
```
Write: **"Phase 3 complete (categories, real IDs, year-boundary analytics, real reconciliation verified). Ready for approval to start Phase 4."** and STOP.

---

## PHASE 4: P2 Persist Envelopes in Room (`ALPHA-030`)

Replace the volatile in-memory envelope store so user envelopes survive process death:

1. **Schema & Explicit Migration (`:applications:seaweed:database`):**
   * Add `EnvelopeEntity` (fields: `envelopeId`, `name`, `limitMinor: Long`, `spentMinor: Long`, `categoryIdsJson` or junction table `EnvelopeCategoryCrossRef`, `createdAtEpochMs: Long`).
   * Add `EnvelopeDao` with reactive `Flow<List<EnvelopeEntity>>`, `insertOrUpdate`, `deleteById`, `updateSpent`, and an atomic `@Transaction suspend fun moveFunds(fromId: String, toId: String, amountMinor: Long)` that symmetrically debits `fromId` AND credits `toId` (validating `amountMinor > 0` and both envelopes exist).
   * Register `EnvelopeEntity` in `SeaweedDatabase`, increment `@Database(version = X + 1)`, write and register explicit `MIGRATION_X_Y` in `DatabaseModule`, and provide `EnvelopeDao` via Hilt.
2. **Room-Backed Repository (`:applications:seaweed:features:spendingcontrol`):**
   * Implement `RoomEnvelopeRepository` backed by `EnvelopeDao` and bind it in `SpendingControlModule` (delete `InMemoryEnvelopeRepository.kt`).
   * Match expenses to envelopes by real **`categoryId`** (not hardcoded `"Starbucks"` / `"Amazon"` / `"Rent"` substrings). If `RulesBasedClassifier` remains as a fallback helper, clearly document its scope and prioritize `categoryId` lookup first.
3. **Remove Hardcoded POC Seed & Wire Delete/MoveFunds:**
   * Delete the hardcoded `$50` POC envelope seed from `MainActivity.kt` (lines ~64–75).
   * Complete the TODO in `EnvelopeViewModel.kt` so delete actually deletes from Room.
   * Verify `InterventionFlowOrchestrator.kt` uses the symmetric `moveFunds` DAO transaction.

### 🛑 CHECKPOINT 4 (STOP HERE)
Run and paste exact output:
```bash
./gradlew :applications:seaweed:database:testDebugUnitTest :applications:seaweed:features:spendingcontrol:testDebugUnitTest :applications:seaweed:apps:mobile:assembleDebug
```
Verify `grep -rn "InMemoryEnvelopeRepository" applications/seaweed || echo "CLEAN"` returns `CLEAN`.
Write: **"Phase 4 complete (Room-persisted envelopes + migration verified). Ready for approval to start Phase 5."** and STOP.

---

## PHASE 5: P2 AI Unification, Minor-Unit Math, Wear Standalone & Correctness Batch (`ALPHA-032`, `ALPHA-033`, `ALPHA-034`, `ALPHA-035`)

1. **`ALPHA-032` (Wear Standalone Seeding):**
   * Ensure `:applications:seaweed:apps:wear` seeds usable default categories/bills on first launch (guarded by a one-time seeded flag, identical to mobile) so fresh Wear installs never open to an empty unusable DB.
2. **`ALPHA-033` (Unify AI Model Defaults & Rename Router):**
   * Define a single `const val DEFAULT_AI_MODEL = "gemini-3.8-flash"` (or your single shared constant in `:model`) and reference it from BOTH `UserSettings.kt` (replacing `gemini-1.5-flash`) and the router.
   * Rename `PlaceholderRouter.kt` -> `FirebaseAiInterpretationRouter.kt` and update `DataModule` + imports.
3. **`ALPHA-034` (Centralize Money Math on Minor Units):**
   * Refactor `FinancialRepository.kt`, `BudgetViewModel.kt`, `BillsViewModel.kt`, and `AddTransactionViewModel.kt` to eliminate `* 100` and `/ 100.0` float math; route all parsing/formatting through `CurrencyUtils` / `StrictMoneyParser` using `Long` minor units.
   * Either thread `UserSettings.currency` through `CurrencyUtils` formatting across UI (removing hardcoded `"$"`), OR if currency selection is not exposed in alpha Settings, remove the dead `currency` field from `UserSettings` and note US-only (`USD`) for Phase 7 docs.
4. **`ALPHA-035` (Small Correctness Batch):**
   * `TransactionsViewModel.kt`: split `isInitialized` into two separate flags (`isCategoryInitialized`, `isTabInitialized`) so passing both initial category and tab works.
   * `CashFlowEngine.kt`: compute `daysUntilOverrun` dynamically from actual spending pace (remove hardcoded `= 5`); return typed message keys/params instead of hardcoded English UI strings in the domain layer, and resolve strings via `strings.xml` in Compose UI.
   * `LocalCashFlowRepository.kt`: implement real multi-month `getHistoricalTrends()` from DB history, or remove the fake placeholder method and its UI entry if not needed for alpha.
   * `BillsViewModel.kt` + `AddBillDialog`: remove hardcoded `categoryId = "misc_id"`; wire a real category picker backed by `CategoryRepository`.
   * `AddTransactionViewModel.kt`: remove the unused injected `ReceiptOrchestrator`; wire `userComment` and `transactionDate` to persist properly (do not drop/reset them to null); replace hardcoded 30-day month pace math with `YearMonth.lengthOfMonth()`.

### 🛑 CHECKPOINT 5 (STOP HERE)
Run and paste exact output:
```bash
grep -rnE '\*\s*100\b|/\s*100\.0\b' applications/seaweed --include="*.kt" | grep -v '/src/test/' | grep -v 'CurrencyUtils' || echo "CLEAN"
grep -rn "PlaceholderRouter" applications/seaweed --include="*.kt" || echo "CLEAN"
./gradlew :applications:seaweed:apps:mobile:assembleDebug :applications:seaweed:apps:wear:assembleDebug
```
Write: **"Phase 5 complete (Wear seeding, AI router unified, minor-unit math & correctness batch verified). Ready for approval to start Phase 6."** and STOP.

---

## PHASE 6: P3 Localization, Injectable Clock & Comprehensive Unit/DAO Test Suite (`ALPHA-050`, `ALPHA-051` lint, `ALPHA-053`, `ALPHA-060`, `ALPHA-061`, `ALPHA-062`)

1. **`ALPHA-050` (Localization & Hardcoded UI Text) & `ALPHA-053` (Previews):**
   * Move all hardcoded English UI strings to `strings.xml` in: `BillsUiRoute.kt` (localized frequency labels + typed category icon mapping), `AnalyticsUiRoute.kt` (use `CurrencyUtils` + string resources instead of `"$%.2f"`), `CashFlowEngine` UI consumers, and `AffordabilityScreen`/`ViewModel` (if kept).
   * Add `@Preview` coverage for any newly added or modified UI sections over 100 lines (`ALPHA-053`).
2. **`ALPHA-060` (Delete Vacuous Benchmark Test):**
   * Delete `CorpusBenchmarkTest.kt` (unless implementing a real fixture-backed runner—do NOT keep hardcoded `hallucinationRate = 0.0` assertions).
3. **`ALPHA-061` (Injectable `Clock` & Aggregator Tests):**
   * Provide `java.time.Clock` (`Clock.systemDefaultZone()`) via Hilt and inject it into `FinancialRepository`, `LocalCashFlowRepository`, `CashFlowEngine`, and `AddTransactionViewModel` (replacing `Calendar.getInstance()`, `LocalDateTime.now()`, `LocalDate.now()`).
   * Add JVM unit tests covering:
     * `FinancialRepositoryTest`: month-boundary filtering, fixed-cost deduction, flexible-money math, empty-DB defaults.
     * `AnalyticsViewModelTest`: weekly + monthly grouping across Dec 2025 -> Jan 2026 year boundary (`ALPHA-016`).
     * `CashFlowEngineTest`: dynamic `daysUntilOverrun` pace math + awareness thresholds.
     * Category overview aggregation including unknown-ID safety.
4. **`ALPHA-062` (DAO & Repository Tests):**
   * Add Room in-memory tests (JVM/Robolectric matching the project's test setup) covering:
     * `TransactionDao` / `CategoryDao` / `BudgetTargetDao`: delete-by-ID, combine category move + budget merge (`ALPHA-014`/`015`).
     * `EnvelopeDao` / `RoomEnvelopeRepository`: CRUD, category-ID lookup, spent updates, symmetric `moveFunds` (`ALPHA-030`).
5. **`ALPHA-051` (Lint Baseline Hygiene):**
   * Run `lintRelease`. Fix all `Fatal` and `Error` issues directly (never suppress new `HardcodedText` or errors in `lint-baseline.xml`). Re-baseline `apps/mobile/lint-baseline.xml` ONLY if pre-existing non-error warnings remain, and report the diff.

### 🛑 CHECKPOINT 6 (STOP HERE)
Run ALL commands and paste the exact pass/fail counts:
```bash
./gradlew :applications:seaweed:model:testDebugUnitTest
./gradlew :applications:seaweed:database:testDebugUnitTest
./gradlew :applications:seaweed:data:testDebugUnitTest
./gradlew :applications:seaweed:features:spendingcontrol:testDebugUnitTest
./gradlew :applications:seaweed:features:cashflow:testDebugUnitTest
./gradlew :applications:seaweed:apps:mobile:testDebugUnitTest
./gradlew :applications:seaweed:apps:wear:testDebugUnitTest
./gradlew :applications:seaweed:apps:mobile:lintRelease
./gradlew :applications:seaweed:apps:wear:lintRelease
```
Write: **"Phase 6 complete (all unit/DAO tests and release lint green). Ready for approval to start Phase 7."** and STOP.

---

## PHASE 7: Docs Truth Parity, Version Bump & Final Release Verification (`ALPHA-070`, `ALPHA-071`, Release Gate)

1. **`ALPHA-070` & `ALPHA-071` (Truthful Documentation Alignment):**
   * Update `docs/publishing/Store.md`: remove false SQLCipher, 30-day purge, multimodal bitmap, and Wear-sync claims; reflect true alpha capabilities (local-first storage, real OCR + text-only AI receipt extraction, Room-persisted envelopes, standalone Wear). Declare US-only if `USD`-only.
   * Update `README.md`: remove "synced from your phone" Wear claim, fix module paths (`:applications:seaweed:apps:mobile:features:*`), and explicitly mark **Pocket Money** as deferred to Alpha 2 (calculator models present in `:model`, UI/DB deferred).
   * Update `docs/architecture/seaweed_security_privacy_architecture.md`: accurately describe standard Android file-based local storage for alpha (SQLCipher planned post-alpha), actual `backup_rules.xml` / `data_extraction_rules.xml` exclusions, Tink image encryption, and Play Integrity App Check.
   * Update `docs/architecture/financial_document_engine_implementation.md`: remove `CorpusBenchmarkTest` 0%-hallucination/99%-accuracy claims, accurately mark Gear 8 DB/purge/review UI as deferred post-alpha.
   * Update `docs/publishing/PreLaunchReadinessReport.md`: replace stale pre-tree claims with fresh verification results from this build.
2. **Version Bump:**
   * Bump `versionCode` strictly higher than the July AABs and set `versionName = "0.1.0-alpha01"` for both mobile and wear.
3. **Final Release Bundle & E2E Audit:**
   * Build fresh release AABs for both mobile and wear.
   * If `scripts/test_seaweed_e2e.sh` exists, run it (`./scripts/test_seaweed_e2e.sh --offline`) and report the exact scoreboard.

### 🛑 CHECKPOINT 7 (FINAL DELIVERY)
Run and paste exact output:
```bash
./gradlew :applications:seaweed:apps:mobile:bundleRelease
./gradlew :applications:seaweed:apps:wear:bundleRelease
```
(Plus `./scripts/test_seaweed_e2e.sh --offline` if present.)

Output a **Final Alpha Punchdown Scorecard** table listing:
1. Every ID (`ALPHA-001` through `ALPHA-071`) with status (`DONE` / `DEFERRED-BY-SCOPE`), files changed, and the exact test/command that verified it.
2. Paths and sizes of the newly built mobile & wear `.aab` files.
3. The exact `ALPHA-063` 10-step manual smoke test checklist ready for the human developer to run on a physical device.

```

---

### Supervisor Red-Flag Guide (What to Check Before Saying "Proceed")

| Checkpoint | Reject Immediately If You See... |
| --- | --- |
| **Phase 0** | The agent already edited files instead of just reporting paths and the Room version. |
| **Phase 1** | Only `assembleDebug` ran—require `assembleRelease` (with R8 minification) and `:wear:assembleDebug` to pass.

 |
| **Phase 2** | `backup_rules.xml` / `data_extraction_rules.xml` still missing `sharedpref` (`finance_crypto_prefs.xml`) or `database` exclusions, or `raw_display_page_1.enc` still hardcoded.

 |
| **Phase 3** | `DeleteCategory` / `CombineCategories` still taking `String` names, or `DocumentPipelineOrchestrator` still hardcoding `receiptTotalReconciled = true`.

 |
| **Phase 4** | `fallbackToDestructiveMigration()` added to `DatabaseModule`, or `moveFunds` decrementing source without crediting target.

 |
| **Phase 5** | Any remaining `* 100` / `/ 100.0` outside `CurrencyUtils`, or `daysUntilOverrun = 5` still hardcoded.

 |
| **Phase 6** | Zero new test counts in `:database` or `:data`, `@Ignore` annotations added, or `CorpusBenchmarkTest` still asserting `hallucinationRate = 0.0`.

 |
| **Phase 7** | `Store.md` or `seaweed_security_privacy_architecture.md` still claiming SQLCipher AES-256, 30-day purge, or Wear phone sync.

 |