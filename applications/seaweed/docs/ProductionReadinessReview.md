# SeaWeed — Production Readiness Review

**Review Date:** December 29, 2026  
**Scope:** `applications/seaweed` (Mobile, Wear OS, Shared Data/Database/Model & Feature Modules)  
**Evaluated Version:** `0.1.0-alpha01` (`versionCode = 5`)  
**Branch / Commit Audited:** `goswift` (`e1782d7ae`)  
**Overall Verdict:** ❌ **NO-GO FOR PRODUCTION** *(Not ready for Google Play Production or external Beta; 5 P0 blockers must be resolved first)*

---

## 1. Executive Summary

SeaWeed has a strong modern Android foundation and an impressive deterministic receipt-processing engine, and recent Alpha punchdown rounds successfully resolved major security, privacy, and manifest issues (removing Stripe/Health/NFC/`AD_ID`, adding Tink per-file receipt encryption, enforcing PII redaction before cloud LLM calls, gating App Check on Play Integrity in release builds, excluding databases/keysets from cloud backups, and publishing a live Privacy Policy on GitHub).

**However, SeaWeed is NOT ready for production.** Deep code and runtime-flow inspection uncovered **five P0 production blockers**—including two silent financial-math corruption bugs that break core expense tracking for real users, a broken spending-control override loop, destructive Room database upgrades that would wipe user ledgers in production, and a non-functional standalone Wear OS app whose store listing claims capabilities that do not exist in code.

### Readiness Scorecard by Domain

| Domain | Status | Summary |
| :--- | :---: | :--- |
| **Build, SDK & 16 KB Compliance** | 🟡 **PARTIAL** | Mobile R8 + 16 KB alignment + `targetSdk = 37` pass; Mobile & Wear clash on `versionCode = 5`; Wear release is unminified. |
| **Core Ledger & Financial Math** | 🔴 **BLOCKER** | User-saved expenses have inverted sign (`+` instead of `-`) and vanish from dashboards; fixed bills & budgets are multiplied by **100x**. |
| **Envelope Spending Control** | 🔴 **BLOCKER** | "Approve Anyway" triggers an infinite decline loop; saved expenses never increment `spentMinor`; classifier only knows 3 hardcoded merchants. |
| **Database & Upgrade Safety** | 🔴 **BLOCKER** | `fallbackToDestructiveMigration(dropAllTables = true)` + `exportSchema = false` + no user export/backup means schema updates wipe all user data. |
| **8-Gear Receipt AI & Crypto** | 🟢 **STRONG** | On-device OCR, `StrictMoneyParser`, `ArithmeticReconciler`, `BundleTrimmer` PII redaction, Tink `StreamingAead`, and Play Integrity App Check are solid. |
| **Wear OS Companion / Standalone** | 🔴 **BLOCKER** | Read-only UI with zero transaction entry, zero bill editing, and zero phone sync—renders `$0` permanently while `PlayStore.md` claims watch entry. |
| **Security, Manifest & Privacy** | 🟢 **GOOD** | Least-privilege manifest, cleartext disabled, backup exclusions active, live GitHub Privacy Policy (`HTTP 200`). Minor dead URL in submission guide. |
| **Automated Test Coverage** | 🔴 **HIGH RISK** | Only 33 unit tests (`32` in `:model`, `1` in `:data`); **0** DAO/Repository/ViewModel tests and **0** instrumented Compose/navigation tests. |

---

## 2. P0 — Showstopper Production Blockers

These issues break core product functionality, corrupt financial numbers, risk permanent user data loss, or block Google Play release uploads.

### P0-1: Expense Sign-Inversion Bug — User-Created & Scanned Expenses Are Invisible to All Dashboards
* **Where:**
  * **Write paths (save positive `amountCents > 0`):**
    * `apps/mobile/features/transaction/.../AddTransactionViewModel.kt` (lines 251–258, 324–335): validates `totalAmount > 0.0` and saves `amountCents = CurrencyUtils.toCents(totalAmount)` (**positive**).
    * `features/receiptcapture/.../SmartReceiptViewModel.kt` (lines 106–116): saves `amountCents = CurrencyUtils.toCents(amount)` (**positive**).
  * **Read & UI paths (filter strictly for negative `amountCents < 0`):**
    * `data/.../FinancialRepository.kt` (lines 42–44, 75): `.filter { it.timestamp >= startOfMonth && it.amountCents < 0 }`
    * `features/cashflow/.../LocalCashFlowRepository.kt` (line 35): `currentMonthTransactions.filter { it.amountCents < 0 }`
    * `apps/mobile/features/transaction/.../AnalyticsViewModel.kt` (lines 89, 145, 193): `transactions.filter { it.amountCents < 0 }`
    * `apps/mobile/features/transaction/.../components/TransactionItem.kt` (line 56) & `apps/wear/.../TransactionListRoute.kt` (line 114): `val isExpense = transaction.amountCents < 0`
* **Why it escaped testing:** `TestDataGenerator.kt` (lines 43–53, 73) explicitly multiplies generated test expenses by `-1.0` (`// Use negative amounts for expenses to match the app logic`), so synthetic developer data worked while real user input did not.
* **Production Impact:** Every real expense entered manually or scanned via receipt is stored as positive income. Home variable spending, flexible money remaining, category cards, budget progress bars, cash flow projections, and analytics charts permanently report **`$0.00` spent**.
* **Required Fix:** Negate expense amounts (`-CurrencyUtils.toCents(...)` or explicit transaction direction/type sign normalization) across `AddTransactionViewModel` and `SmartReceiptViewModel`, and enforce with a `FinancialRepository` + `AddTransactionViewModel` integration unit test.

---

### P0-2: 100x Multiplier Bug on Fixed Bills & Total Budgeted Amounts
* **Where:** `data/src/main/java/com/zoewave/probase/seaweed/data/FinancialRepository.kt` (lines 23–32, 47–48)
  ```kotlin
  recurringExpenseRepository.getTotalMonthlyImpactCents(), // Already returns Long cents!
  ...
  budgetTargetRepository.getTotalBudgetedAmountCents(),    // Already returns Long cents!
  ) { settings, fixedCosts, transactions, budgeted, categories ->
      val income = (settings.monthlyIncome * 100).toLong()
      val fixed = (fixedCosts * 100).toLong()              // BUG: 100x cents!
      ...
      val budgetedCents = (budgeted * 100).toLong()        // BUG: 100x cents!
  ```
* **Root Cause:** `BillsViewModel.kt` (lines 55, 69) and `BudgetViewModel.kt` (line 34) already store `averageAmountCents` and `limitAmountCents` in minor units (cents), and `getTotalMonthlyImpactCents()` / `getTotalBudgetedAmountCents()` sum those `Long` cent values. When `FinancialRepository` migrated from legacy dollar flows to `*Cents()` flows, the `* 100` multipliers were left behind.
* **Production Impact:** Entering a `$1,500.00` monthly rent (`150,000` cents) yields `totalFixedCostsCents = 15,000,000` (**`$150,000.00`** on Home and Bills screens, driving `realStartingBalanceCents` deeply negative). Entering a `$500.00` budget yields **`$50,000.00`** in `totalBudgetedAmountCents`.
* **Required Fix:** Use `val fixed = fixedCosts` and `val budgetedCents = budgeted` directly without `* 100`, and migrate `UserSettings.monthlyIncome` to minor units (`monthlyIncomeCents: Long`) as well.

---

### P0-3: Broken Spending-Control Envelopes & Infinite "Approve Anyway" Override Loop
* **Where:**
  * `features/spendingcontrol/.../InterventionFlowOrchestrator.kt` (lines 21–70)
  * `apps/mobile/features/transaction/.../AddTransactionViewModel.kt` (lines 182–188, 291–339)
  * `features/spendingcontrol/.../RulesBasedClassifier.kt` (lines 8–23)
* **Four Compounding Defects:**
  1. **Unescapable Override Loop:** Tapping **"Approve Anyway"** dispatches `InterventionAction.Override`. `InterventionFlowOrchestrator.resolveIntervention()` only sets `_interventionState.value = null` (`// Logic to mark as allowed for next retry` is unimplemented), and `AddTransactionViewModel` immediately calls `saveTransaction()`, which re-runs `interceptTransaction()` and pops the same decline dialog back up infinitely.
  2. **Envelope Balances Never Update on Save:** Neither `AddTransactionViewModel.saveTransaction()` nor `SmartReceiptViewModel.saveTransaction()` ever calls `envelopeRepository.updateSpentAmount(...)`. Envelope `spentMinor` never reflects saved transactions (nor decrements when transactions are deleted).
  3. **Classifier Ignores Selected Category:** `interceptTransaction()` does not receive the user's resolved `categoryId`; instead it passes `merchantName` to `RulesBasedClassifier`, a mock POC that only checks for `"Starbucks"`, `"Amazon"`, and `"Rent"` and maps all other merchants to `"misc_id"`.
  4. **Incomplete `MoveFunds`:** `InterventionAction.MoveFunds` decrements `spentMinor` on the source envelope instead of transferring limit between envelopes, uses a non-atomic read-modify-write in `RoomEnvelopeRepository.updateSpentAmount()`, and has no UI button in `InterventionDialog.kt`.
* **Required Fix:** Pass the resolved `categoryId` directly into `interceptTransaction()`, bypass interception when `overrideApproved = true` on the retry save, derive envelope monthly spend reactively from `TransactionDao` (eliminating drift between transactions and `spentMinor`), and either implement atomic `EnvelopeDao.moveFunds()` + UI or remove `MoveFunds`.

---

### P0-4: Destructive Room Migration Configuration Risks Total Production Data Wipe
* **Where:**
  * `database/.../di/DatabaseModule.kt` (line 25): `.fallbackToDestructiveMigration(dropAllTables = true)` with **zero** `.addMigrations(...)` registered.
  * `database/.../SeaweedDatabase.kt` (lines 19–20): `version = 3, exportSchema = false`.
* **Production Impact:** Because SeaWeed is local-only and explicitly excludes `database` from Android Cloud Backup and device-to-device transfer (`backup_rules.xml`, `data_extraction_rules.xml`), shipping `fallbackToDestructiveMigration(dropAllTables = true)` to production means **the very next database version bump (`v3 -> v4`) will silently delete 100% of every user's financial history, budgets, bills, categories, and envelopes**.
* **Required Fix:**
  1. Enable `exportSchema = true` in `SeaweedDatabase`, configure the Room KSP `room.schemaLocation` directory (`database/schemas`), and commit `3.json` as the locked production v1 baseline.
  2. Remove `fallbackToDestructiveMigration(dropAllTables = true)` before any public track release and add `MigrationTestHelper` tests in `:database`.

---

### P0-5: Wear OS Product Gap, Unminified Release Build & Play Console `versionCode` Collision
* **Where:**
  * `apps/mobile/build.gradle.kts` (lines 14–15) & `apps/wear/build.gradle.kts` (lines 13–14, 37–40)
  * `apps/wear/features/{home,transactions,bills}/...`
  * `docs/publishing/PlayStore.md` (line 36)
* **Three Release Blockers:**
  1. **`versionCode` Collision (`5` == `5`):** Both Mobile and Wear declare `versionCode = 5` and `versionName = "0.1.0-alpha01"`. Google Play Console rejects uploading Mobile and Wear AABs with identical version codes to the same track (violating `docs/publishing/Release.md`'s documented split scheme, e.g., Mobile `10000` / Wear `50000+`).
  2. **Wear App Is Permanently `$0` / Empty With False Store Copy:** `PlayStore.md` advertises *"Standalone Wear OS Support: Default categories seeded directly on watch for quick standalone transaction entry."* In actual code, the Wear app has **no** transaction entry UI, **no** income/budget configuration UI, **no** bill editor (all 7 seeded bills default to `0L` and are filtered out by `WearBillsViewModel.kt:27`), and **no** Wearable Data Layer sync from the phone. On a real watch, every screen is permanently `$0` and empty.
  3. **Unminified Wear Release Build:** `apps/wear/build.gradle.kts` does not enable `isMinifyEnabled = true`, `isShrinkResources = true`, `proguardFiles(...)`, or `ndk.debugSymbolLevel` on `release`.
* **Required Fix:** Either withhold the Wear AAB from v1.0 Production (and remove the Wear bullet from `PlayStore.md`) until Wearable Data Layer sync or watch quick-add is built, **or** implement watch quick-expense entry + distinct `versionCode` + R8 minification before shipping Wear.

---

## 3. P1 — High-Priority Production Gaps (Must Fix Before v1.0 General Availability)

### P1-1: Broken Location Capture Feature Contradicts Manifest & Privacy Policy
* `AddTransactionViewModel.kt` (lines 167–178) handles `AddTransactionUiEvent.CaptureLocation` by calling `locationRepository.updateLocation()`.
* Meanwhile, `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` are absent from the merged release manifest, and `PrivacyPolicy.md` (§4) explicitly states: *"SeaWeed does not request access to your location."*
* **Action:** Remove the dead location capture button, `LocationRepository` injection, and lat/lng fields from `AddTransactionUiRoute`/`AddTransactionViewModel` so users do not tap a silently failing button (and to avoid any Play Policy misrepresentation risk).

### P1-2: Unbounded Encrypted Receipt Storage Leak & Incomplete Data Reset
* **Orphaned `.enc` Files:** Every scan in `DocumentPipelineOrchestrator.kt` (lines 94–100) writes `${documentId}_raw_page_1.enc` and `${documentId}_clean_page_1.enc` to `filesDir/evidence_images`. Those paths are never linked to `TransactionEntity` and never deleted if the user cancels `AddTransaction`, rescans, or deletes a transaction. Over hundreds of receipts, app storage grows indefinitely with no cleanup worker.
* **Incomplete `ClearAllData` & No Production Reset Button:** `SettingsUiRoute.kt` (line 189) gates `"Clear All Local Data"` behind `BuildConfig.DEBUG`, and `SettingsViewModel.kt` (lines 69–74) only clears `transactions` and `user_settings`—leaving `budgets`, `recurring_expenses`, `envelopes`, `categories`, `credit_cards`, and `evidence_images/*.enc` intact despite the dialog promising *"This will permanently delete all transactions, envelopes, and settings."*
* **Action:** Provide a production user-facing **"Delete All Local Data"** option in Settings (or `DataDeletionScreen`) that wipes all Room tables (`db.clearAllTables()` + re-seeding defaults), clears DataStore preferences, and deletes `filesDir/evidence_images`. Also clean up `.enc` files when a scan is discarded or its transaction is deleted.

### P1-3: Zero Backup / Export / Phone-Upgrade Path for Local-Only Financial Data
* Because `backup_rules.xml` and `data_extraction_rules.xml` exclude the Room database and Tink keysets from cloud backup and device-to-device transfer, a user who buys a new phone or resets their device loses 100% of their financial records.
* **Action:** For a production personal-finance app, add at minimum **CSV / JSON ledger export & import** (or passphrase-encrypted local backup export via Android Storage Access Framework).

### P1-4: Floating-Point Money Math & Non-USD Scale Bugs at UI/Repository Boundaries
* While the 8-Gear receipt engine (`StrictMoneyParser`, `ArithmeticReconciler`) properly uses strict `Long` minor units, the app layer still uses `Double` arithmetic:
  * `CurrencyUtils.toCents(dollars: Double)` (`core/util/.../CurrencyUtils.kt:11`): `(dollars * 100).toLong()` truncates instead of rounding (`19.99 * 100` / IEEE-754 binary float representations like `29.20` or `1.13 * 100 = 112.99999999999999 -> 112L`, losing 1 cent!).
  * `AddTransactionViewModel.kt` (line 219): `amountMinor / 100.0` ignores `CurrencyAmount` decimal scale (`JPY` scale 0, `KWD` scale 3).
  * `AddTransactionViewModel.kt` (line 272): `30 - LocalDate.now().dayOfMonth` produces **`-1` days remaining** on the 31st of any 31-day month.
  * `BillsViewModel.kt` (lines 55, 69), `BudgetViewModel.kt` (line 34), `EnvelopeManagementUiRoute.kt` (line 221), and `LocalCashFlowRepository.kt` (line 34) all use `(Double * 100).toLong()`.
* **Action:** Parse UI text inputs directly with `StrictMoneyParser` / `BigDecimal` -> `Long` minor units (`movePointRight(scale).setScale(0, RoundingMode.HALF_UP).longValueExact()`), and replace `30 - dayOfMonth` with `YearMonth.now(clock).lengthOfMonth() - today.dayOfMonth`.

### P1-5: Domain Placeholders & Unwired Fields Still Present in Production Features
* `CashFlowEngine.kt` (lines 36–46): hardcodes `daysUntilOverrun = 5 // Placeholder logic` and emits non-localized English sentences from the domain layer.
* `LocalCashFlowRepository.kt` (lines 47–51): `getHistoricalTrends()` is a placeholder returning only the current month.
* `BillsViewModel.kt` (line 71): `BillsUiEvent.AddExpense` ignores `event.category` and hardcodes `categoryId = "misc_id" // Placeholder`.
* `AddTransactionViewModel.kt` (lines 111, 206, 226): injects unused legacy `ReceiptOrchestrator`, accepts `userComment` in `processReceiptImage()` without forwarding it, and discards parsed receipt dates (`transactionDate = null`).
* `AndroidManifest.xml` (line 9): declares `android.permission.POST_NOTIFICATIONS`, yet no notification channels, bill reminders, or runtime permission prompts exist in `applications/seaweed`. Remove `POST_NOTIFICATIONS` until notifications are actually implemented.

### P1-6: Automated Test Coverage & Clock Determinism
* Current executed test count from `./scripts/test_seaweed_e2e.sh`:
  * `:applications:seaweed:model`: **32 tests** (0 failures) — strong coverage of 8-Gear receipt pipeline & `PocketMoneyCalculator`.
  * `:applications:seaweed:data`: **1 test** (`EvidenceFileEncryptionTest`).
  * `:database`, `:features:spendingcontrol`, `:features:cashflow`, `:features:receiptcapture`, `:apps:mobile`, `:apps:wear`: **0 unit tests, 0 instrumented tests**.
* **Action:** Inject `java.time.Clock` via Hilt (replacing `Calendar.getInstance()`, `LocalDate.now()`, `LocalDateTime.now()`, `System.currentTimeMillis()`) and add unit + Room in-memory tests covering:
  1. Manual & receipt expense save -> negative `amountCents` -> Home/Budget/CashFlow/Analytics reflection (regression guard for **P0-1** & **P0-2**).
  2. Envelope intercept -> decline -> override retry -> save -> reactive spend calculation (regression guard for **P0-3**).
  3. Room schema migration tests via `MigrationTestHelper` (regression guard for **P0-4**).
  4. Year-boundary analytics grouping (`Dec -> Jan`) and month-end (`day = 31`) cash-flow pace math.

### P1-7: Submission Guide URL Mismatch & Long-Term Privacy Policy Hosting
* **Verified Live URL:** `SettingsUiRoute.kt` (line 32) and `PrivacyPolicy.md` point to `https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/PrivacyPolicy.md`, which currently returns **HTTP 200** and matches local `docs/legal/PrivacyPolicy.md` byte-for-byte.
* **Dead URL in Submission Docs:** `docs/publishing/GooglePlaySubmissionGuide.md` (lines 8 and 63) still instructs entering `https://zoewave.com/seaweed/privacy_policy.html`, which currently times out and fails to resolve! Entering that URL into Play Console will trigger an immediate **Broken Privacy Policy Link** rejection.
* **Production Hosting Recommendation:** Update `GooglePlaySubmissionGuide.md` immediately to match the live URL, and before commercial v1.0 launch, host a rendered static HTML page on an owned domain (`https://zoewave.com/seaweed/privacy`) so your legal URL never breaks if the GitHub repository is renamed, restructured, or made private.

---

## 4. P2 — Release Hygiene, Bundle Size & Documentation Polish

1. **Experimental `:glass` XR Module Packaged in Production Mobile App:**
   * `apps/mobile/build.gradle.kts` (lines 65, 68–70) bundles `:applications:seaweed:apps:mobile:features:glass`, `androidx.glimmer.*`, and `androidx.projected` into the main phone AAB, along with 8 ungated `Log.d(...)` calls in `SeaweedAudioInterface.kt` and `GlassesActivity.kt`. Gate logs behind `BuildConfig.DEBUG` or move `:glass` behind a non-production flavor/dynamic feature until XR Glasses support is ready.
2. **ProGuard, Lint & Doc Cleanup:**
   * Remove stale `net.sqlcipher.**` rules from `apps/mobile/proguard-rules.pro` (lines 25–26).
   * Burn down and delete `apps/mobile/lint-baseline.xml` so release lint runs zero-baseline clean.
   * Align `docs/publishing/PreLaunchReadinessReport.md` (`debugSymbolLevel = "FULL"`) with `apps/mobile/build.gradle.kts` (`"SYMBOL_TABLE"`).
   * Remove unused injections (`testDataGenerator` in `HomeViewModel`, `envelopeRepository` in `MainActivity`, `orchestrator` in `AddTransactionViewModel`).
3. **Dual Receipt Capture Flows:**
   * `seaweedNavEntryProvider.kt` wires both `AddTransaction` (which uses the modern 8-Gear `DocumentPipelineOrchestrator`) and `SmartReceipt` (which still uses the older shared `ReceiptOrchestrator`). Consolidate on the 8-Gear `DocumentPipelineOrchestrator` or remove unreachable `SmartReceipt` routes to avoid maintaining two divergent receipt engines.

---

## 5. What Is Already Production-Grade (Strengths to Preserve)

* **8-Gear Deterministic Financial Receipt Pipeline (`:model` & `:data`):** Evidence-bound `PostLlmSemanticValidator`, `StrictMoneyParser`, `ArithmeticReconciler`, `DeterministicConfidenceGate` (real reconciliation gating unverified receipts), and `SpatialLayoutEngine` are thoughtfully engineered and well-tested.
* **Privacy-Preserving AI Architecture:** Zero raw receipt bitmaps are sent to cloud LLMs; OCR runs locally via ML Kit, `BundleTrimmer` strips PII and masks account numbers before cloud fallback, BYOK keys use `x-goog-api-key` headers (never URL query strings), and `PipelineGearLogger.isDebugEnabled` is gated to `BuildConfig.DEBUG` in `SeaweedApp.onCreate()`.
* **Cryptographic Storage & App Attestation:** Receipt images are encrypted at rest with Google Tink `StreamingAead` (`AES256_GCM_HKDF_4KB`) using per-document filenames and associated-data binding; `AppCheckInitializer` strictly enforces `PlayIntegrityAppCheckProviderFactory` in release builds.
* **Modern Android Architecture & Manifest Hygiene:** Clean multi-module Hilt DI, Jetpack Navigation 3, adaptive `WindowSizeClass` layouts, lifecycle-safe `collectAsStateWithLifecycle()` throughout, 16 KB native ELF page alignment (`useLegacyPackaging = false`), `minSdk = 34` / `targetSdk = 37`, cleartext traffic disabled, and `AD_ID` / AdServices / NFC / Health services cleanly stripped from the merged release manifest.

---

## 6. Recommended Path to Production (`v1.0.0`)

1. **Milestone 1 — Fix Core Math & Control Loop (Unblocks Internal/Closed Beta):**
   * Fix **P0-1** (expense negative sign on save in `AddTransactionViewModel` & `SmartReceiptViewModel`) and **P1-4** (`BigDecimal`/`StrictMoneyParser` cent conversion, eliminating `Double * 100` truncation).
   * Fix **P0-2** (remove duplicate `* 100` on `fixedCosts` and `budgeted` in `FinancialRepository`).
   * Fix **P0-3** (pass resolved `categoryId` to envelope interception, honor `Override` on retry, compute envelope spend reactively from transactions).
2. **Milestone 2 — Lock Schema & User Data Sovereignty:**
   * Fix **P0-4** (enable Room `exportSchema = true`, commit baseline schema JSON, remove `fallbackToDestructiveMigration` before public release).
   * Fix **P1-2** & **P1-3** (expose full user-facing "Delete All Local Data" including `.enc` receipt cleanup, and add CSV/JSON export-import).
3. **Milestone 3 — Scope Trim, Tests & Release Packaging (Production Gate):**
   * Decide **P0-5** (defer Wear AAB from v1.0 + remove Wear claim from `PlayStore.md`, **or** add Wear quick-add/sync + split `versionCode` + Wear R8).
   * Remove unpermitted Location capture UI (**P1-1**), unused `POST_NOTIFICATIONS` permission (**P1-5**), and fix `BillsViewModel` category mapping + `CashFlowEngine` placeholders (**P1-5**).
   * Add `:data`, `:database`, `:spendingcontrol`, and `:mobile` unit/DAO/smoke tests (**P1-6**).
   * Update `versionName = "1.0.0"`, verify `GooglePlaySubmissionGuide.md` Privacy Policy URL (**P1-7**), and pass `./scripts/test_seaweed_e2e.sh` with `FAIL : 0` and signed AAB verification on a physical device.
