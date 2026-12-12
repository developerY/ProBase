# Seaweed Alpha Punchdown List

Date: 2026-12-12. Source: full-tree code review of `applications/seaweed`
(154 Kotlin files outside `build/`, all Gradle files, all of `docs/`).
The July AABs in `apps/mobile/release` and `apps/wear/release` predate the
current source and prove nothing about this tree.

How to use: work top to bottom. P0 gates everything. Each P1 item blocks
alpha. P2 items are high value and mostly cheap. P3 is polish. Check off an
item only when its acceptance criteria pass on a clean build.

Priorities: P0 = build gate, P1 = alpha blocker, P2 = should fix,
P3 = polish.

---

## P0 — Build gate (do first)

### ALPHA-001 — Clean build passes for mobile and wear

- Area: build / DI.
- Files:
  - `data/src/main/java/com/zoewave/probase/seaweed/data/finance/worker/PurgeExpiredEvidenceWorker.kt`
  - `database/src/main/java/com/zoewave/probase/seaweed/database/finance/FinancialDocumentDao.kt`
  - `database/src/main/java/com/zoewave/probase/seaweed/database/di/DatabaseModule.kt`
  - `database/src/main/java/com/zoewave/probase/seaweed/database/SeaweedDatabase.kt`
- Problem: `PurgeExpiredEvidenceWorker` injects `FinancialDocumentDao`, but no
  Hilt binding exists. `DatabaseModule` does not provide it, the finance
  entities are not registered in `SeaweedDatabase`, and a repo-wide grep found
  no other provider. `SeaweedApp` injects `HiltWorkerFactory`, so Dagger
  should fail with a missing-binding error for both apps.
- Fix options:
  1. Fastest: delete `PurgeExpiredEvidenceWorker.kt`,
     `database/.../finance/FinancialDocumentDao.kt`, and
     `database/.../finance/Entities.kt` until Gear 8 is really built.
  2. Full: register the finance entities in `SeaweedDatabase`, add the DAO
     accessor, provide it in `DatabaseModule`, and implement the missing
     `@Insert` / `@Query` methods the worker needs.
- Acceptance:
  - `./gradlew :applications:seaweed:apps:mobile:assembleDebug` passes.
  - `./gradlew :applications:seaweed:apps:wear:assembleDebug` passes.
  - `./gradlew :applications:seaweed:apps:mobile:assembleRelease` passes
    with `isMinifyEnabled = true`.

---

## P1 — Alpha blockers

### ALPHA-010 — Remove test-data button from the home top bar

- Area: home UI / data integrity.
- Files:
  - `apps/mobile/features/home/src/main/java/com/zoewave/probase/seaweed/mobile/home/ui/HomeUiRoute.kt` (line ~112)
  - `apps/mobile/features/home/src/main/java/com/zoewave/probase/seaweed/mobile/home/ui/HomeViewModel.kt`
  - `data/src/main/java/com/zoewave/probase/seaweed/data/TestDataGenerator.kt`
- Problem: the home top bar has a permanent `AddRandomTransaction` action.
  Every tap writes a fake transaction into the real user database.
- Fix: delete the action, or gate it behind `BuildConfig.DEBUG` so release
  builds never show it. Keep `TestDataGenerator` for debug/test source sets
  only if possible.
- Acceptance: no debug or test-data affordance is visible anywhere in a
  release build; release APK contains no `TestDataGenerator` reference
  reachable from UI.

### ALPHA-011 — Debug-gate "Generate test data" in Settings

- Area: settings / data integrity.
- Files:
  - `apps/mobile/features/settings/src/main/java/com/zoewave/probase/seaweed/mobile/settings/ui/SettingsUiRoute.kt` (lines ~179-187)
  - `apps/mobile/features/settings/src/main/java/com/zoewave/probase/seaweed/mobile/settings/ui/SettingsViewModel.kt`
- Problem: "Generate test data" writes 150 fake transactions plus budgets
  with no undo and no "clear all data" path.
- Fix: show the Developer Options section only on debug builds. If you keep
  it for alpha testing, add a destructive-confirm "Clear all local data"
  action next to it.
- Acceptance: release Settings shows no developer section; debug Settings
  shows both generate and clear actions, and clear returns the app to the
  fresh-install state.

### ALPHA-012 — Decide SQLCipher: wire it or stop claiming encryption

- Area: security / truth in docs.
- Files:
  - `database/src/main/java/com/zoewave/probase/seaweed/database/di/DatabaseModule.kt`
  - `database/build.gradle.kts`, `data/build.gradle.kts` (line ~25)
  - `docs/architecture/seaweed_security_privacy_architecture.md`
  - `docs/publishing/PreLaunchReadinessReport.md`, `docs/publishing/Store.md`
- Problem: docs and Store listing claim SQLCipher AES-256, but
  `DatabaseModule` builds plain Room with `BundledSQLiteDriver`. The
  `net.zetetic:android-database-sqlcipher:4.5.4` dependency sits unused in
  `:data` (wrong module; `:database` builds the DB) with a hardcoded version.
- Fix option A (encrypt): move the SQLCipher dep to `:database` via the
  version catalog, build Room with the SQLCipher `SupportFactory`, generate
  the passphrase on first launch, wrap it with the Tink Android-Keystore
  master key, and verify Room 3.0.3 (`androidx.room3`) compatibility.
- Fix option B (honest alpha): remove the dependency and rewrite every
  encryption claim in the security doc, pre-launch report, Store listing,
  and privacy policy to say plaintext local storage for alpha.
- Acceptance: either a rooted-device inspection shows ciphertext in
  `seaweed_db`, or zero encryption claims remain in docs, listing, and
  in-app legal text.

### ALPHA-013 — Fix backup and data-extraction rules

- Area: security / backup.
- Files:
  - `apps/mobile/src/main/res/xml/backup_rules.xml`
  - `apps/mobile/src/main/res/xml/data_extraction_rules.xml`
  - `apps/mobile/src/main/AndroidManifest.xml` (`allowBackup="true"`)
- Problem: both rule files `<include domain="file" path="." />` with zero
  `<exclude>` entries, so the DB, `evidence_images/`, and Tink keyset prefs
  are all backed up to cloud and device transfer. The security doc promises
  the opposite.
- Fix: add explicit `<exclude>` entries for the database file(s), the
  encrypted image directory, Tink keyset SharedPreferences
  (`finance_crypto_prefs`), and any AI consent store, for both
  `cloud-backup` and `device-transfer`. Reconsider `allowBackup` if
  SQLCipher is wired (ciphertext restored without the Keystore key is
  unrestorable).
- Acceptance: `bmgr`-triggered backup set contains none of the excluded
  paths; rules reviewed against the security doc line by line.

### ALPHA-014 — Fix category delete / combine / add (currently silent no-ops)

- Area: categories / data integrity.
- Files:
  - `apps/mobile/features/home/src/main/java/com/zoewave/probase/seaweed/mobile/home/ui/CategoryGridRoute.kt` (lines ~110-150)
  - `apps/mobile/features/home/src/main/java/com/zoewave/probase/seaweed/mobile/home/ui/HomeViewModel.kt` (lines ~50-62)
  - `database/src/main/java/com/zoewave/probase/seaweed/database/TransactionDao.kt`
- Problem: the grid passes category *names* into `DeleteCategory` and
  `CombineCategories`, but the DAO matches on `categoryId`, so delete and
  merge silently do nothing. Combine also deletes the source budget instead
  of merging it. `AddCategory` is an empty stub.
- Fix:
  1. Pass `CategoryOverview.id` (not `.name`) through the events.
  2. Delete: remove transactions by ID, delete the budget, delete the
     `CategoryEntity` (resolve the TODO in `HomeViewModel`).
  3. Combine: move transactions `from -> to`, merge budget limits
     (`to.limit + from.limit`) instead of dropping one, then delete `from`.
  4. Add: insert a real `Category` with a generated ID via
     `CategoryRepository`.
- Acceptance: manual pass over add, delete (with confirm dialog), and
  combine; transaction counts, budgets, and overviews update; no orphaned
  `categoryId` values remain (spot-check DB).

### ALPHA-015 — Resolve category names to real IDs on transaction save

- Area: transactions / data integrity.
- Files:
  - `apps/mobile/features/transaction/src/main/java/com/zoewave/probase/seaweed/mobile/transaction/ui/AddTransactionViewModel.kt` (line ~333)
  - `features/receiptcapture/src/main/java/com/zoewave/probase/seaweed/features/receiptcapture/ui/SmartReceiptViewModel.kt` (line ~109)
- Problem: manual entry saves the typed category string as `categoryId`;
  SmartReceipt falls back to a nonexistent `"general_id"`. Both break
  category maps, overviews, filters, and envelope matching.
- Fix: resolve through `CategoryRepository.getCategoryByName()`; on miss,
  either create the category or force the user to pick an existing one.
  Never persist an ID that has no `CategoryEntity`.
- Acceptance: every `TransactionEntity.categoryId` in the DB has a matching
  `CategoryEntity` after the manual, receipt, and SmartReceipt flows.

### ALPHA-016 — Fix Analytics year-boundary grouping

- Area: analytics / correctness.
- Files:
  - `apps/mobile/features/transaction/src/main/java/com/zoewave/probase/seaweed/mobile/transaction/ui/AnalyticsViewModel.kt` (lines ~106-135)
- Problem: weekly trends group by week-of-year with no year, monthly trends
  group by `Month` with no year, so Dec 2025 and Dec 2026 merge into one
  bucket with a misleading label and timestamp.
- Fix: group by year+week (`weekBasedYear` + week) and year+month
  (`YearMonth`); label accordingly (e.g. "Dec '25").
- Acceptance: unit tests with transactions spanning New Year show separate
  buckets; labels are unambiguous.

### ALPHA-017 — Implement or remove the 30-day evidence purge

- Area: privacy / workers.
- Files:
  - `data/src/main/java/com/zoewave/probase/seaweed/data/finance/worker/PurgeExpiredEvidenceWorker.kt`
  - `database/src/main/java/com/zoewave/probase/seaweed/database/finance/FinancialDocumentDao.kt`
  - `SeaweedApp` or a Hilt initializer (scheduling site)
- Problem: `doWork()` is commented-out pseudocode returning success, the
  worker is never scheduled, and the DAO lacks the select/insert methods a
  real purge needs. The 30-day purge promise is fiction.
- Fix option A: implement the query for expired verified documents, delete
  `.enc` files then metadata via `purgeRawEvidenceMetadata()`, and schedule
  a daily/weekly `PeriodicWorkRequest` with the Hilt worker factory.
- Fix option B: delete the worker and strip every 30-day-purge claim from
  docs, Store listing, and the review-screen badge text.
- Acceptance: either a time-advanced test shows `.enc` files deleted, OCR
  rows dropped, and manifests retained; or no purge claim remains anywhere.

### ALPHA-018 — Stop faking reconciliation and evidence persistence

- Area: receipt pipeline / honesty.
- Files:
  - `data/src/main/java/com/zoewave/probase/seaweed/data/finance/pipeline/DocumentPipelineOrchestrator.kt` (lines ~149-156)
  - `apps/mobile/features/transaction/src/main/java/com/zoewave/probase/seaweed/mobile/transaction/ui/AddTransactionViewModel.kt` (lines ~232-253, ~326-328)
- Problem: `ArithmeticValidationSummary` is hardcoded to
  `receiptTotalReconciled = true` ("Simulating a match"), and the
  ViewModel logs "Generated 4 HMAC digests; committed to SQLCipher DB"
  without doing either. Amount extraction also does
  `amountMinor / 100.0`, ignoring currency scale (wrong for JPY/KWD/CLF).
- Fix:
  1. Call the real `ArithmeticReconciler` (already instantiated in the
     orchestrator) and thread its summary through the gate.
  2. Delete or rewrite the false Gear-8 log line to describe what the code
     actually persists (a plain `Transaction`).
  3. Convert `CurrencyAmount` to display text via scale-aware math
     (`toBigDecimal()`), never `/ 100.0`.
- Acceptance: a receipt whose line items do not add up lands in
  `NEEDS_USER_REVIEW_DRAFT`, never `VERIFIED_FINAL`; no log line claims
  work the code does not perform.

### ALPHA-019 — Fix evidence-file collision and plaintext temp files

- Area: receipt pipeline / privacy.
- Files:
  - `data/src/main/java/com/zoewave/probase/seaweed/data/finance/pipeline/DocumentPipelineOrchestrator.kt` (lines ~86-110)
  - `data/src/main/java/com/zoewave/probase/seaweed/data/finance/crypto/TinkStreamingFileEncryptor.kt`
- Problem: every scan writes fixed names `raw_display_page_1.enc` and
  `clean_ocr_page_1.enc`, so each receipt overwrites the last. Raw receipt
  bytes are also staged in unencrypted `cacheDir` temp files before
  encryption. `renameTo` result is ignored, so a failed move is silent.
- Fix:
  1. Name outputs per document (`${documentId}_raw_page_${n}.enc`).
  2. Encrypt from memory streams instead of cache temp files, or shred
     temp files in a `finally` block.
  3. Check the `renameTo` result (or use atomic move) and throw on failure.
- Acceptance: scanning two receipts keeps two distinct `.enc` pairs; no
  plaintext receipt bytes remain under `cacheDir` after a scan.

---

## P2 — Should fix before alpha

### ALPHA-030 — Persist envelopes in Room (drop the in-memory repo)

- Area: spending control / flagship feature.
- Files:
  - `features/spendingcontrol/src/main/java/com/zoewave/probase/seaweed/features/spendingcontrol/data/InMemoryEnvelopeRepository.kt`
  - `features/spendingcontrol/src/main/java/com/zoewave/probase/seaweed/features/spendingcontrol/di/SpendingControlModule.kt`
  - `apps/mobile/src/main/java/com/zoewave/probase/seaweed/mobile/MainActivity.kt` (lines ~64-75)
  - `features/spendingcontrol/src/main/java/com/zoewave/probase/seaweed/features/spendingcontrol/ui/EnvelopeViewModel.kt` (line ~71)
  - `features/spendingcontrol/src/main/java/com/zoewave/probase/seaweed/features/spendingcontrol/domain/InterventionFlowOrchestrator.kt`
- Problem: envelopes live in a `MutableStateFlow` and vanish on process
  death; `MainActivity` seeds a hardcoded $50 POC envelope on every launch;
  envelope delete is a TODO; `MoveFunds` decrements the source without
  crediting the target; `RulesBasedClassifier` only knows Starbucks, Amazon,
  and Rent.
- Fix:
  1. Add `EnvelopeEntity` + DAO to `:database`, bump the DB version with an
     explicit migration, and bind a Room-backed `EnvelopeRepository`.
  2. Delete the POC seed; seed nothing or seed from a first-run default set
     guarded by a "seeded" flag.
  3. Implement delete; fix `MoveFunds` to move limit/spent symmetrically.
  4. At minimum, document the classifier as POC-grade in code and alpha
     notes; ideally match on real category IDs instead of merchant
     substrings.
- Acceptance: envelopes survive restart; add/delete/move-funds round-trip;
  no hardcoded merchant or limit values remain in shipped code paths.

### ALPHA-031 — Remove dead modules and unreachable code

- Area: modularity / binary size.
- Delete or disconnect:
  - `apps/mobile/features/documentcapture/` — empty skeleton, not in
    `settings.gradle.kts`, not a dependency. Delete the directory.
  - `features/main/` — no sources, yet depended on by mobile and wear.
    Delete the module, its `settings.gradle.kts` include, and both
    dependency lines.
  - `apps/mobile/features/smartcamera/` — manifest only, zero code, drags
    in the full CameraX stack. Delete, or implement, or drop the dependency
    until it has code.
  - `apps/mobile/features/review/.../DocumentReviewScreen.kt` — placeholder
    ("image would be rendered here"), unreachable from nav. Delete or finish
    per ALPHA-017/018.
  - `data/.../finance/crypto/ManifestHmacGenerator.kt` and
    `TinkStreamingFileEncryptor.decryptStream()` — never called. Delete, or
    wire into the review/decrypt path.
  - Commented-out Affordability/SmartCamera destinations in
    `SeaweedDestination.kt`, `seaweedNavEntryProvider.kt`, and
    `HomeUiRoute.kt`. Either ship the (real, existing) Affordability code
    or cut it and the `:features:affordability` dependency.
- Acceptance: every remaining module has sources reachable from an app;
  AAB size drops; no commented-out nav blocks remain.

### ALPHA-032 — Decide the Wear story: sync or standalone

- Area: wear / truth in docs.
- Files:
  - `apps/wear/` (app + 3 feature modules), `apps/wear/build.gradle.kts`
  - `README.md` (wear section)
- Problem: no phone-to-watch sync exists (no Data Layer dependency), and
  the watch never seeds defaults, so it shows its own empty database while
  the README promises "synced from your phone."
- Fix option A: add `play-services-wearable`, sync transactions/bills/
  settings phone -> watch, seed watch defaults on first run.
- Fix option B: declare Wear standalone-for-alpha, seed its defaults, and
  rewrite the README + Store text to match.
- Acceptance: either watch data mirrors the phone within seconds, or all
  sync claims are gone and the watch seeds usable defaults.

### ALPHA-033 — Unify AI model defaults and router naming

- Area: AI configuration.
- Files:
  - `model/src/main/java/com/zoewave/probase/seaweed/model/UserSettings.kt` (`gemini-1.5-flash`)
  - `data/src/main/java/com/zoewave/probase/seaweed/data/finance/pipeline/PlaceholderRouter.kt` (line ~41, `gemini-3.8-flash`)
- Problem: two different default models; the class named
  `PlaceholderRouter` is the real production router.
- Fix: single `DEFAULT_AI_MODEL` constant referenced by both; rename the
  class to `FirebaseAiInterpretationRouter` (or similar) and update
  `DataModule` binding + docs.
- Acceptance: one constant, one name; grep finds no `gemini-1.5-flash`
  vs `gemini-3.8-flash` divergence.

### ALPHA-034 — Centralize money math on minor units

- Area: money correctness.
- Files:
  - `data/src/main/java/com/zoewave/probase/seaweed/data/FinancialRepository.kt` (lines ~30-48)
  - `apps/mobile/features/budget/.../BudgetViewModel.kt` (line ~35)
  - `apps/mobile/features/bills/.../BillsViewModel.kt` (lines ~56, ~72)
  - `apps/mobile/features/transaction/.../AddTransactionViewModel.kt`
- Problem: engine code is strict minor-units, but repositories and
  ViewModels do `Double * 100` / `/ 100.0`, and `UserSettings.currency` is
  ignored while `$` is hardcoded across UI.
- Fix: route every conversion through `CurrencyUtils`; store income and
  bill/budget inputs as minor units as close to the UI boundary as
  possible; either honor `currency` or remove the field and declare US-only
  alpha in the Store listing.
- Acceptance: grep for `* 100` / `/ 100.0` outside `CurrencyUtils` and tests
  returns nothing; currency field is honored or gone.

### ALPHA-035 — Small correctness fixes batch

- `apps/mobile/features/transaction/.../TransactionsViewModel.kt` —
  `setInitialCategory` and `setInitialTab` share one `isInitialized` flag,
  so passing both drops the second. Use two flags.
- `features/cashflow/.../domain/CashFlowEngine.kt` — `daysUntilOverrun = 5`
  is a hardcoded placeholder and awareness messages are English UI strings
  in the domain layer. Compute the overrun from pace, and return message
  keys/params resolved in the UI layer.
- `features/cashflow/.../data/LocalCashFlowRepository.kt` —
  `getHistoricalTrends()` is a placeholder wrapping the current month.
  Implement real history or remove the API and its UI entry.
- `apps/mobile/features/bills/.../BillsViewModel.kt` — `AddExpense`
  hardcodes `categoryId = "misc_id"` and ignores the passed category.
  Thread a real category picker through `AddBillDialog`.
- `apps/mobile/features/transaction/.../AddTransactionViewModel.kt` —
  injected `ReceiptOrchestrator` is unused (only
  `documentPipelineOrchestrator` is used); `userComment` is accepted then
  ignored; `transactionDate` is always reset to null; pace math assumes a
  30-day month. Remove the dead dep, wire or drop the comment/date, use
  real month length.
- `data/.../finance/crypto/ManifestHmacGenerator.kt` — hex parsing in
  `verifyHmac` sits outside the try/catch; malformed input crashes instead
  of returning false. Move it inside (or delete per ALPHA-031).
- Acceptance: each bullet verified by its flow or a unit test; no dead
  injected dependency remains in `AddTransactionViewModel`.

---

## P3 — Polish

### ALPHA-050 — Localization and hardcoded UI text batch

- `features/affordability/.../AffordabilityScreen.kt` and
  `AffordabilityViewModel.kt` — hardcoded English strings ("Seaweed
  Affordability Check", "Starting analysis..."). Move to `strings.xml`.
- `features/cashflow/.../CashFlowEngine.kt` — see ALPHA-035.
- `apps/mobile/features/review/.../DocumentReviewScreen.kt` — hardcoded
  badge text and coral color (or delete per ALPHA-031).
- `BillsUiRoute.kt` frequency label uses `frequency.name` formatting;
  category icon mapping uses magic ID strings. Localize the label, map
  icons via a typed field.
- `AnalyticsUiRoute.kt` builds `"$%.2f"` labels inline; route through
  `CurrencyUtils` + string resources.
- Acceptance: `lint` reports no `HardcodedText` in shipped (non-debug)
  code; UI renders correctly in at least one non-English locale smoke pass.

### ALPHA-051 — ProGuard and baseline hygiene

- `apps/mobile/proguard-rules.pro` keeps `com.zoewave.probase.kocolor.**`
  (a different app; copy-paste leftover). Remove unless shared models
  genuinely require it.
- SQLCipher keep rules stay only if ALPHA-012 chooses encryption.
- `apps/mobile/lint-baseline.xml` — re-baseline after the P1/P2 fixes and
  confirm zero new warnings; do not baseline away `HardcodedText` in new
  code.
- Acceptance: release build + `lintRelease` green with a reviewed
  baseline diff.

### ALPHA-052 — Logging hygiene

- `AddTransactionViewModel` uses `android.util.Log` with AI output; the
  pipeline logger has a debug flag. Ensure no PII (amounts, merchants,
  receipt text) is logged in release builds: route everything through
  `PipelineGearLogger` with release logging disabled, and strip or redact
  existing `Log.d/e` call sites carrying user data.
- Acceptance: release logcat during a full receipt flow shows no amounts,
  merchant names, or receipt text.

### ALPHA-053 — God-file decomposition (opportunistic)

- `AddTransactionUiRoute.kt` (811 lines), `HomeUiRoute.kt` (727),
  `TransactionsUiRoute.kt` (597), `AnalyticsUiRoute.kt` (567). No behavior
  change required for alpha, but split the next feature touch into
  section composables + previews. Add missing `@Preview` coverage for new
  sections as you go.
- Acceptance: no new 200+ line composable lands without a preview.

---

## Testing tasks

### ALPHA-060 — Delete or implement the vacuous benchmark test

- File: `model/src/test/java/com/zoewave/probase/seaweed/model/finance/benchmark/CorpusBenchmarkTest.kt`
- Problem: asserts hardcoded constants (`hallucinationRate = 0.0`), so the
  documented "0% hallucination / 99%+ accuracy" claims rest on nothing.
- Fix: delete the file and the claims, or implement a real held-out corpus
  runner over checked-in fixtures.
- Acceptance: every metric quoted in
  `docs/architecture/financial_document_engine_implementation.md` traces to
  a test that executes real code.

### ALPHA-061 — Make time injectable and test the aggregators

- Files: `data/.../FinancialRepository.kt` (`Calendar.getInstance()`),
  `features/cashflow/.../LocalCashFlowRepository.kt` and `CashFlowEngine`
  (`LocalDateTime.now()`), `AddTransactionViewModel` (`LocalDate.now()`).
- Fix: inject a `Clock` (e.g. `java.time.Clock` via Hilt) everywhere
  month boundaries, pace, and trends are computed.
- Tests to add:
  - `FinancialRepository`: month-boundary filtering, fixed-cost deduction,
    flexible-money math, empty-DB defaults.
  - `AnalyticsViewModel` grouping incl. ALPHA-016 year boundaries.
  - `CashFlowEngine` summary + awareness thresholds.
  - Category overview aggregation incl. unknown-ID fallback.
- Acceptance: new tests run on JVM (`:data` + `:model` + `:features:*`
  unit tests green) and cover each fixed P1/P2 math bug.

### ALPHA-062 — Repository and DAO coverage for the touched paths

- `TransactionDao` / `CategoryDao` / `BudgetTargetDao`: delete-by-ID,
  category move, budget merge semantics from ALPHA-014/015.
- `EnvelopeRepository` (Room impl from ALPHA-030): CRUD, per-category
  lookup, spent updates, `MoveFunds` symmetry.
- Purge path (if ALPHA-017 option A): time-advanced worker test asserting
  `.enc` deletion, OCR-row drop, manifest retention, verified-event
  survival with nulled `documentId`.
- Acceptance: `./gradlew :applications:seaweed:database:testDebugUnitTest
  :applications:seaweed:data:testDebugUnitTest` green (add Robolectric or
  JVM Room tests as the modules require).

### ALPHA-063 — Manual alpha smoke script (run before every upload)

1. Fresh install: defaults seed (9 categories, 7 bills at 0), no crash.
2. Set income; add a manual transaction; check home hero math by hand.
3. Scan a receipt: correct total prefill; save; transaction appears with a
   real category.
4. Scan a receipt whose lines do not add up: lands in review, never
   silently committed.
5. Bills tab: edit amounts, add a bill with a real category, delete one.
6. Categories: add, delete (confirm), combine two; budgets merge.
7. Envelopes: create, exceed via a purchase, see intervention, override
   and cancel paths; restart the app, envelopes persist.
8. Analytics + heatmap render with 0, 1, and 200 transactions.
9. Receipt scan twice: two evidence files kept, no overwrite.
10. Release build: no test-data buttons, no debug screens, no PII in
    logcat; backup/restore round-trip keeps the app working.

---

## Docs and listing updates

### ALPHA-070 — Rewrite claims to match the alpha reality

- `docs/publishing/Store.md`: MULTIMODAL AI automation, "BYOK
  Intelligence", "Zero-Footprint", envelope enforcement — keep only what
  ALPHA-012/017/030 deliver. Declare US-only if currency stays hardcoded.
- `README.md`: fix "synced from your phone" (ALPHA-032); fix stale
  `:features:*` module paths (actual paths are
  `:applications:seaweed:apps:mobile:features:*`).
- `docs/architecture/seaweed_security_privacy_architecture.md`: align
  SQLCipher, backup exclusions, purge, and Keystore-master-key claims with
  ALPHA-012/013/017 outcomes.
- `docs/architecture/financial_document_engine_implementation.md`: mark
  Gear 8 + purge + review UI as implemented or cut; tie benchmark claims
  to ALPHA-060.
- `docs/publishing/PreLaunchReadinessReport.md`: re-run or retract — the
  current PASS predates the tree and asserts SQLCipher/JNI behavior the
  code does not have.
- Acceptance: every user-facing claim (listing, README, privacy policy,
  in-app legal strings) is true of the uploaded AAB.

### ALPHA-071 — Pocket Money scope decision

- Files: `docs/features/PocketMoney.md`,
  `docs/features/BuildPocketMoney.md`,
  `model/.../finance/PocketMoneyCalculator.kt` (+ tests).
- Problem: only the pure calculator + models + tests exist (build plan
  phases 2-5: entities, migration, DAO, repository, UI — all missing).
- Fix: either schedule phases 2-5 for this alpha (see the build plan's own
  checklists) or explicitly defer and remove Pocket Money from alpha
  messaging. Do not ship the calculator silently unreferenced without a
  decision.
- Acceptance: alpha scope doc states Pocket Money in or out, with the
  matching code state.

---

## Alpha release checklist (after P0-P2)

- [ ] P0 clean build green (debug + release, mobile + wear).
- [ ] All P1 items accepted; P2 items accepted or explicitly deferred.
- [ ] `:model`, `:data`, `:database` unit tests green; ALPHA-063 smoke
  script passed on a physical latest-gen phone.
- [ ] `versionCode` bumped past the July AABs; `versionName` set for the
  alpha track (e.g. `0.1.0-alpha01`).
- [ ] Release AABs rebuilt from this tree; stale July AABs and the 64 MB
  `apps/wear/release/mapping.txt` removed or regenerated (do not commit
  huge regenerated artifacts without need).
- [ ] Play Internal track upload: mobile + wear AABs, Store listing from
  ALPHA-070, privacy policy + data-deletion URLs live.
- [ ] Crash reporting verified with a forced test crash on the alpha
  build; analytics `device_platform` tagging confirmed.

---

## Appendix — Quick reference

Modules to delete or disconnect (ALPHA-031):
`apps/mobile/features/documentcapture`, `features/main`,
`apps/mobile/features/smartcamera` (until implemented),
`apps/mobile/features/review` (until implemented),
`ManifestHmacGenerator` + `decryptStream` (until wired),
commented Affordability/SmartCamera nav (+ dep if cut).

Key toolchain (from `gradle/libs.versions.toml`): minSdk 34, targetSdk 37,
AGP 9.5.3, Kotlin 2.4.20, Room 3.0.3 (`androidx.room3`), Hilt 2.60.1,
SQLCipher dep currently unused 4.5.4 (spec said 4.19.1).

Unverified in review (sandbox blocked Gradle execution): compilation,
all test runs, lint, and release assembly. ALPHA-001 covers this.

