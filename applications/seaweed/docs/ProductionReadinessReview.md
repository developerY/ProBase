# SeaWeed — Production Readiness Review & v1.0.0 Remediation Report

**Review Date:** December 29, 2026  
**Scope:** `applications/seaweed` (Mobile, Wear OS, Shared Data/Database/Model & Feature Modules)  
**Target Release Version:** `1.0.0` (`mobile versionCode = 6`, `wear versionCode = 50006`)  
**Overall Verdict:** ✅ **READY FOR PRODUCTION SIGNING & PLAY CONSOLE ROLLOUT** *(All 5 P0 blockers, all P1 gaps, and P2 release-hygiene items remediated and verified — `76 PASS / 0 FAIL`)*

---

## 1. Executive Summary

An initial deep code and runtime audit of `0.1.0-alpha01` (`versionCode = 5`) uncovered five P0 production blockers (expense sign-inversion, 100x fixed-bill/budget multiplier, infinite envelope override loop, destructive Room migrations, and Wear OS feature/`versionCode`/R8 gaps), alongside P1 data-sovereignty, floating-point money math, test-coverage, and documentation URL gaps.

All **P0**, **P1**, and **P2** items identified in that audit have now been remediated across `applications/seaweed` and verified through automated unit/DAO/migration tests, zero-baseline `lintRelease`, R8-minified Mobile & Wear App Bundles, and `./scripts/test_seaweed_e2e.sh`.

### Remediated Readiness Scorecard by Domain

| Domain | Initial Audit | Current Status | Verification Summary |
| :--- | :---: | :---: | :--- |
| **Build, SDK & 16 KB Compliance** | 🟡 **PARTIAL** | 🟢 **READY** | Mobile (`versionCode = 6`) & Wear (`versionCode = 50006`) both build minified `1.0.0` release AABs; 14/14 64-bit `.so` libraries pass 16 KB ELF alignment; `targetSdk = 37`. |
| **Core Ledger & Financial Math** | 🔴 **BLOCKER** | 🟢 **READY** | Expenses persist as negative minor units (`amountCents < 0L`) via `SeaweedMoney` (`BigDecimal`); duplicate `* 100` multipliers in `FinancialRepository` removed; restored missing `SaveButton` in `AddTransactionUiRoute`. |
| **Envelope Spending Control** | 🔴 **BLOCKER** | 🟢 **READY** | `InterventionFlowOrchestrator` honors caller `categoryId`, breaks the `Override` loop via one-shot override token + `bypassIntervention`, wires `MoveFunds` to atomic `EnvelopeDao.moveFunds()`, and computes monthly spend reactively from `TransactionDao`. |
| **Database & Upgrade Safety** | 🔴 **BLOCKER** | 🟢 **READY** | Removed `fallbackToDestructiveMigration(dropAllTables = true)`; registered non-destructive Room 3 `MIGRATION_1_2` & `MIGRATION_2_3`; enabled `exportSchema = true` and generated `schemas/.../3.json`. |
| **8-Gear Receipt AI & Crypto** | 🟢 **STRONG** | 🟢 **READY** | Multi-scale ISO-4217 receipt amounts and ISO dates populate `AddTransactionViewModel`; orphaned `.enc` evidence files are cleaned on cancel, rescan, transaction delete, and full wipe. |
| **Wear OS Standalone App** | 🔴 **BLOCKER** | 🟢 **READY** | Added standalone Wear quick-expense entry (`-$5`, `-$10`, `-$20`, `-$50` with category cycling), wrist monthly-income stepper, `SeaweedMoney` formatting, split `versionCode = 50006`, and R8 minification. |
| **Security, Manifest & Privacy** | 🟢 **GOOD** | 🟢 **READY** | Removed unused `POST_NOTIFICATIONS` permission and dead location/Google Pay UI; added user-facing JSON/CSV backup export-import & full local data wipe in Settings; updated `GooglePlaySubmissionGuide.md` to live GitHub Privacy Policy URL (`HTTP 200`). |
| **Automated Test Coverage** | 🔴 **HIGH RISK** | 🟢 **READY** | Expanded from 33 to **46 passing unit/DAO/migration tests across 15 suites** covering `SeaweedMoney`, Room v1→v3 migration, `EnvelopeDao`, `FinancialRepository`, `InterventionFlowOrchestrator`, `CashFlowEngine`, and `AddTransactionViewModel`. |

---

## 2. P0 Blockers — Root Causes & Verified Fixes

### P0-1: Expense Sign-Inversion Bug — ✅ FIXED
* **Root Cause:** `AddTransactionViewModel` and `SmartReceiptViewModel` previously saved user expenses with positive `amountCents > 0`, whereas `FinancialRepository`, `LocalCashFlowRepository`, `AnalyticsViewModel`, and transaction list items filter expenses strictly by `amountCents < 0L` (and `SaveButton` had been accidentally omitted from `AddTransactionContent` when Stripe UI was removed).
* **Fix Implemented:**
  * Created `SeaweedMoney` (`model/.../finance/SeaweedMoney.kt`) enforcing exact `BigDecimal` minor-unit math and negative minor-unit persistence for expenses (`-totalPositiveCents` / `expenseCentsFromMajor`).
  * Restored `SaveButton(...)` and inline `errorMessage` feedback in `AddTransactionUiRoute.kt`, and updated both `AddTransactionViewModel.kt` and `SmartReceiptViewModel.kt` to persist negative minor units.
  * Covered by `SeaweedMoneyTest` and `AddTransactionViewModelTest`.

### P0-2: 100x Multiplier Bug on Fixed Bills & Total Budgeted Amounts — ✅ FIXED
* **Root Cause:** `FinancialRepository.kt` multiplied `recurringExpenseRepository.getTotalMonthlyImpactCents()` and `budgetTargetRepository.getTotalBudgetedAmountCents()` by `100`, even though both flows already emit `Long` minor units (cents).
* **Fix Implemented:**
  * Removed duplicate `* 100` scaling in `FinancialRepository.kt`, converted `monthlyIncome` via `SeaweedMoney.dollarsToCents(...)`, and injected `java.time.Clock` via `DataModule`.
  * Covered by `FinancialRepositoryTest`.

### P0-3: Broken Spending-Control Envelopes & Infinite "Approve Anyway" Override Loop — ✅ FIXED
* **Root Cause:** `InterventionAction.Override` cleared `_interventionState` without recording approval, causing the immediate retry save to re-trigger the decline dialog indefinitely; `interceptTransaction` ignored the user's selected `categoryId`; and envelope balances never updated from ledger transactions.
* **Fix Implemented:**
  * Added `categoryId: String? = null` and one-shot `approvedOverrideSignature` to `InterventionFlowOrchestrator.kt`, plus `bypassIntervention = true` on `Override` retry in `AddTransactionViewModel.kt`.
  * Updated `RoomEnvelopeRepository.kt` to compute current-month spend reactively from `TransactionDao` (`amountCents < 0L` matching `envelope.categoryIds`), wired `InterventionAction.MoveFunds` to atomic `EnvelopeDao.moveFunds(...)`, and added envelope delete controls in `EnvelopeManagementUiRoute.kt`.
  * Covered by `InterventionFlowOrchestratorTest` and `AddTransactionViewModelTest`.

### P0-4: Destructive Room Migration Configuration — ✅ FIXED
* **Root Cause:** `DatabaseModule.kt` configured `.fallbackToDestructiveMigration(dropAllTables = true)` with `exportSchema = false`, risking 100% user ledger loss on any future schema upgrade.
* **Fix Implemented:**
  * Created `SeaweedMigrations.kt` with explicit non-destructive Room 3 `MIGRATION_1_2` and `MIGRATION_2_3` (`PRAGMA table_info(user_settings)` inspection preserving legacy v1 rows with `currency` column and creating `envelopes`).
  * Removed `fallbackToDestructiveMigration` in `DatabaseModule.kt`, enabled `exportSchema = true` in `SeaweedDatabase.kt`, and generated baseline schema `database/schemas/com.zoewave.probase.seaweed.database.SeaweedDatabase/3.json`.
  * Covered by `SeaweedMigrationsAndDaoTest` (verifying real SQLite v1→v3 upgrade preserves legacy transactions and user settings).

### P0-5: Wear OS Product Gap, Unminified Release Build & `versionCode` Collision — ✅ FIXED
* **Root Cause:** Mobile and Wear shared `versionCode = 5`, Wear `release` lacked R8 minification, and Wear had no standalone expense or income input.
* **Fix Implemented:**
  * Configured `apps/wear/build.gradle.kts` with split `versionCode = 50006` (Mobile `versionCode = 6`), `versionName = "1.0.0"`, `isMinifyEnabled = true`, `isShrinkResources = true`, `ndk.debugSymbolLevel = "SYMBOL_TABLE"`, and Serialization/Room/Tink keep rules in `apps/wear/proguard-rules.pro`.
  * Added standalone **Quick Log** (`-$5`, `-$10`, `-$20`, `-$50` with category cycling) and **Monthly Income** (`-500` / `+500`) controls on Wear `HomeRoute.kt` / `HomeViewModel.kt`, plus `SeaweedMoney` formatting and human-readable category names across Wear Home, Transactions, and Bills screens.

---

## 3. P1 & P2 Remediations Summary

* **P1-1 (Unpermitted Location & Dead Payment UI):** Removed dead location button, `SeaweedGooglePayButton`, and unused location/maps/googlepay dependencies from `:apps:mobile:features:transaction`.
* **P1-2 & P1-3 (Encrypted Evidence Cleanup, Full Data Wipe & User Backup/Restore):** Created `SeaweedDataManagementService` (`:data`) and wired a production-visible **Data Management & Backup** card in `SettingsUiRoute` / `SettingsViewModel` supporting **Export Backup (JSON)**, **Restore Backup (JSON)**, **Export Transactions (CSV)**, and **Delete All Local Data** (wiping all Room tables + `filesDir/evidence_images/*.enc` and re-seeding defaults). Also wired `.enc` cleanup when cancelling scans or deleting transactions in `AddTransactionViewModel`, `HomeViewModel`, and `TransactionsViewModel`.
* **P1-4 (Exact Money Math & Calendar Accuracy):** Replaced binary float cent conversions across `AddTransactionViewModel`, `SmartReceiptViewModel`, `BillsViewModel`, `BudgetViewModel`, `FinancialRepository`, `EnvelopeManagementUiRoute`, `LocalCashFlowRepository`, `AnalyticsViewModel`, and Wear screens with `SeaweedMoney` (`BigDecimal`), ISO-4217 `currencyScale` formatting, and `YearMonth.lengthOfMonth() - dayOfMonth`.
* **P1-5 (Domain Placeholders & Least-Privilege Manifest):** Replaced hardcoded `daysUntilOverrun = 5` and hardcoded English domain strings in `CashFlowEngine` with dynamic pace-to-overrun calculation and localized string resources; implemented real 6-month `getHistoricalTrends()` in `LocalCashFlowRepository`; mapped `ExpenseCategory` to canonical seeded category IDs in `BillsViewModel`; and removed unused `POST_NOTIFICATIONS` from `apps/mobile/src/main/AndroidManifest.xml`.
* **P1-7 (Publishing Documentation Parity):** Replaced dead `https://zoewave.com/seaweed/privacy_policy.html` references in `docs/publishing/GooglePlaySubmissionGuide.md` with the verified live URL (`https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/PrivacyPolicy.md`), and aligned `PreLaunchReadinessReport.md`, `Release.md`, and `PlayStore.md` to `v1.0.0`.
* **P2 (Release Hygiene):** Removed ungated `Log.d` calls in `SeaweedAudioInterface.kt` and `GlassesActivity.kt`, removed stale `net.sqlcipher.**` rules from `apps/mobile/proguard-rules.pro`, deleted `apps/mobile/lint-baseline.xml`, and removed unused DI fields in `MainActivity` and `HomeViewModel`.

---

## 4. Verification Evidence (`v1.0.0`)

* **Unit, DAO & SQLite Migration Tests:** **46 tests across 15 suites — 46 PASSED, 0 FAILED** (`:model` 36, `:database` 2, `:data` 2, `:features:spendingcontrol` 2, `:features:cashflow` 3, `:apps:mobile:features:transaction` 1).
* **Zero-Baseline Release Lint:** `:applications:seaweed:apps:mobile:lintRelease` and `:applications:seaweed:apps:wear:lintRelease` both passed with **0 Fatal, 0 Error** and no `lint-baseline.xml`.
* **Minified Release App Bundles:**
  * `applications/seaweed/apps/mobile/build/outputs/bundle/release/mobile-release.aab` (`versionCode = 6`, `versionName = "1.0.0"`, R8 mapping & baseline profile bundled, 14/14 64-bit `.so` libraries 16 KB aligned).
  * `applications/seaweed/apps/wear/build/outputs/bundle/release/wear-release.aab` (`versionCode = 50006`, `versionName = "1.0.0"`, R8 minified & resource-shrunk).
* **End-to-End Audit Suite (`./scripts/test_seaweed_e2e.sh`):** **`PASS : 76 | FAIL : 0`**.

---

## 5. Remaining Human-Only Pre-Publish Sign-Offs

1. **Keystore Signing:** Sign `mobile-release.aab` and `wear-release.aab` with `SeaWeed.jks` via Android Studio (*Build -> Generate Signed Bundle / APK*) and run `./scripts/test_seaweed_e2e.sh --signed-aab <path>`.
2. **Play Console App Content & Data Safety:** Submit declarations per `docs/publishing/GooglePlaySubmissionGuide.md` (declaring Firebase Analytics, Crashlytics, Play Integrity App Check, and optional PII-redacted cloud receipt text processing, using the verified live Privacy Policy URL).
3. **Firebase & Proxy Verification:** Confirm Anonymous Auth is enabled, Play App Signing SHA-256 is registered for Play Integrity App Check, and `kocolor-gemma-proxy` allows project `786488326984`.
4. **Physical Device Smoke Test:** Install signed release builds on a physical phone (and optional Wear OS watch) to smoke-test camera OCR receipt capture, envelope override/move-funds, and JSON/CSV backup export.
