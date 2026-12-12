Seaweed alpha review: not yet, but close on the core loop

  I read the full tree (154 Kotlin files outside build/, all of docs/, all Gradle files). The core money-tracking loop is solid and modern, but the current tree has one probable build break, test controls
  shipped in production UI, and several documented features that are stubs. Your July AABs predate the November–December code, so they prove nothing about this tree.

  0. Verify first: the app may not compile
  
  PurgeExpiredEvidenceWorker.kt injects FinancialDocumentDao, but nothing provides it: DatabaseModule.kt has no such binding, the finance entities are not registered in SeaweedDatabase.kt, and a repo-wide grep
  found no other provider. Since SeaweedApp injects HiltWorkerFactory, Dagger should fail with a missing-binding error for both mobile and wear. I could not run Gradle here (sandbox blocks it), so run a clean
  ./gradlew :applications:seaweed:apps:mobile:assembleDebug before anything else. Cheapest fix: delete the worker and the finance DAO/entities until Gear 8 is really built, or bind them properly.

  Must fix before alpha

  • Test-data button on the home screen. HomeUiRoute.kt:112 (HomeUiRoute.kt) puts AddRandomTransaction in the top bar; every tap writes a fake transaction into the real database. Gate it behind
    BuildConfig.DEBUG or remove it.
  • "Generate test data" in Settings writes 150 fake transactions plus budgets with no undo (SettingsUiRoute.kt:179-187 (SettingsUiRoute.kt), TestDataGenerator.kt). Same treatment: debug-only, plus a "clear
    all data" option if you keep it.
  • Database is unencrypted. The security doc and pre-launch report claim SQLCipher, but DatabaseModule.kt:22 (DatabaseModule.kt) builds plain Room with BundledSQLiteDriver. The SQLCipher dependency sits
    unused in the wrong module (data/build.gradle.kts). Either wire SQLCipher or stop claiming encryption in the Store listing ("secure, local database") and privacy policy.
  • Backup rules contradict the security doc. backup_rules.xml and data_extraction_rules.xml include everything, while the doc promises exclusions for the DB, evidence images, and keyset prefs. Add the
    <exclude> rules.
  • Category delete/combine/add are silent no-ops. CategoryGridRoute.kt:113-146 (CategoryGridRoute.kt) passes category names, but TransactionDao (TransactionDao.kt) matches on categoryId, so nothing is ever
    deleted or merged; AddCategory is an empty stub in HomeViewModel.kt:59 (HomeViewModel.kt). Pass IDs, and merge budgets on combine instead of deleting the source budget.
  • Free-text category IDs corrupt data. AddTransactionViewModel.kt:333 (AddTransactionViewModel.kt) saves the typed category string as categoryId ("Assuming category is the ID here for now"), and
    SmartReceiptViewModel.kt:109 (SmartReceiptViewModel.kt) falls back to a nonexistent "general_id". Resolve names to real IDs via CategoryRepository (it already has getCategoryByName).
  • Analytics merges years. AnalyticsViewModel.kt:108-135 (AnalyticsViewModel.kt) groups weekly trends by week-of-year and monthly trends by month, both without year, so Dec 2025 and Dec 2026 merge. Group by
    year+week and year+month.
  • Purge worker is a stub. PurgeExpiredEvidenceWorker.kt:19-39 (PurgeExpiredEvidenceWorker.kt) is commented-out pseudocode returning success, is never scheduled, and its DAO has no insert or select methods.
    The "30-day auto-purge" privacy promise is currently fiction. Either implement and schedule it or remove the claim.
  • Reconciliation is faked. DocumentPipelineOrchestrator.kt:150-156 (DocumentPipelineOrchestrator.kt) hardcodes receiptTotalReconciled = true ("Simulating a match"), and AddTransactionViewModel.kt:326-328
     (AddTransactionViewModel.kt) logs HMAC/SQLCipher commits it never performs. Same file overwrites raw_display_page_1.enc on every scan and writes raw receipt bytes to unencrypted cache temp files. Fix the
    filename collision and temp-file exposure at minimum; don't log persistence you don't do.

  Should fix (cheap, high value)

  • Envelopes evaporate on restart. InMemoryEnvelopeRepository (InMemoryEnvelopeRepository.kt) plus a hardcoded $50 POC seed in MainActivity.kt:64-75 (MainActivity.kt) means the flagship "decision-time
    control" feature is a demo. Persist envelopes in Room, implement envelope delete (TODO in EnvelopeViewModel.kt:71 (EnvelopeViewModel.kt)), and fix MoveFunds, which only decrements the source without
    crediting the target.
  • Delete dead modules and code. documentcapture (empty, not in settings), features/main (no sources, yet depended on by both apps), smartcamera (manifest only, drags in CameraX), DocumentReviewScreen
    (placeholder, unreachable from nav), ManifestHmacGenerator/decryptStream (never called), commented-out Affordability/SmartCamera nav. Dead code inflates the AAB and the review surface.
  • Wear app has no data and no sync. No default seeding, no Data Layer dependency, so "synced from your phone" in the README is false; the watch shows its own empty DB. Either add sync or reposition Wear as
    standalone.
  • Unify AI model defaults (gemini-1.5-flash in UserSettings.kt vs gemini-3.8-flash in PlaceholderRouter.kt:41 (PlaceholderRouter.kt), which is also misnamed since it's the real router).
  • Money math consistency. The engine side is strict minor-units (StrictMoneyParser (StrictMoneyParser.kt) is genuinely good), but FinancialRepository (FinancialRepository.kt), budgets, and bills do
    Double * 100 conversions, and amountMinor / 100.0 in AddTransaction ignores currency scale. Centralize on CurrencyUtils and respect UserSettings.currency (currently ignored; $ is hardcoded across UI — fine
    for a US-only alpha if declared).
  • Small correctness items: TransactionsViewModel shares one isInitialized flag between category and tab, so one is dropped when both are passed; CashFlowEngine hardcodes daysUntilOverrun = 5 and returns
    English UI strings from the domain layer; BillsViewModel.AddExpense hardcodes "misc_id"; TinkStreamingFileEncryptor ignores renameTo result; ManifestHmacGenerator.verifyHmac parses hex outside its
    try/catch.

  What's genuinely good

  Architecture is clean and modern: Hilt throughout, stateIn/combine reactive ViewModels, collectAsStateWithLifecycle, Nav3 with a serializable destination model, adaptive ListDetailPaneScaffold layouts, Wear
  with SwipeDismissableSceneStrategy, Room 3 + KSP, minSdk 34 / targetSdk 37, per-feature modules with isolated string resources. The finance-engine design (evidence-bound validation, PII redaction,
  deterministic gates) and its tests (EndToEndPipelineGearsTest (EndToEndPipelineGearsTest.kt), parser/registry/mapper tests) are the strongest code in the repo. Privacy Policy and Data Deletion screens are
  properly wired with localized strings.

  Feature status
  
  ┌────────────────────────────────────────────────────┬─────────────────────────────────────────────┐
  │ Area                                               │ Status                                      │
  ├────────────────────────────────────────────────────┼─────────────────────────────────────────────┤
  │ Transactions, bills, budgets, analytics, cash flow │ Working, needs the fixes above              │
  ├────────────────────────────────────────────────────┼─────────────────────────────────────────────┤
  │ Receipt AI pipeline (Gears 1–7)                    │ Working locally, reconciliation faked       │
  ├────────────────────────────────────────────────────┼─────────────────────────────────────────────┤
  │ Envelopes/intervention                             │ Demo-grade (in-memory, mock classifier)     │
  ├────────────────────────────────────────────────────┼─────────────────────────────────────────────┤
  │ Pocket Money                                       │ Calculator + tests only; no DB, repo, or UI │
  ├────────────────────────────────────────────────────┼─────────────────────────────────────────────┤
  │ Gear 8 persistence, purge worker, review screen    │ Stubs or dead code                          │
  ├────────────────────────────────────────────────────┼─────────────────────────────────────────────┤
  │ Affordability, SmartCamera, SmartReceipt route     │ Coded but unreachable from nav              │
  ├────────────────────────────────────────────────────┼─────────────────────────────────────────────┤
  │ Glass/XR                                           │ Experimental but coherent; needs BYOK key   │
  ├────────────────────────────────────────────────────┼─────────────────────────────────────────────┤
  │ Wear                                               │ Runs standalone; no phone sync              │
  └────────────────────────────────────────────────────┴─────────────────────────────────────────────┘

  Testing
  
  Only :model has unit tests (9 files, mostly real and good), except CorpusBenchmarkTest (CorpusBenchmarkTest.kt), which asserts hardcoded constants and proves nothing — delete or implement it. No ViewModel,
  repository, DAO, or screenshot tests exist. For alpha, add at minimum: FinancialRepository aggregation tests (it's all untestable Calendar.getInstance()/LocalDate.now() clocks — inject clocks), category-ID
  resolution tests, and Analytics grouping tests covering the year-boundary bug.

  Suggested order

  1. Clean build to confirm or refute the Hilt break. 2. Remove or debug-gate test-data controls. 3. Fix category ID bugs (grid ops + add-transaction resolution). 4. Fix backup rules and the SQLCipher-or-docs
     decision. 5. Analytics year grouping + pipeline filename/temp-file issues. 6. Delete dead modules. 7. Decide what Pocket Money, envelopes persistence, and Wear sync mean for this alpha, and cut the rest
     from the Store listing.
