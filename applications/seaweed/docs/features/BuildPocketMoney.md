# Task: Build "SeaWeed — Pocket Money" (Strict Phased Implementation with Mandatory Checkpoints)

You are implementing the **Pocket Money** feature inside the **SeaWeed** Android app.

## 🚨 NON-NEGOTIABLE RULES (READ BEFORE TOUCHING ANY FILE)

If you violate ANY of these rules, your work will be rejected:

1. **STOP AT EVERY CHECKPOINT.** Complete **only** the current Phase. Run its exact verification commands. Report the real command output. **WAIT for user approval** before starting the next Phase. Do NOT implement multiple phases in one turn.
2. **ZERO FLOATING-POINT MONEY MATH.** Never use `Double` or `Float` for money anywhere (Entities, DAOs, ViewModels, UI parsing, or Tests). Every monetary value MUST be a `Long` in integer minor units (e.g., `$13.60` = `1360L`). Parse all user-entered money strings via `StrictMoneyParser.parse()`.
3. **LEDGER-DERIVED BALANCE ONLY (NO MUTABLE BALANCE COLUMN).** Do NOT store a `currentBalanceMinor` column on the wallet table. The wallet balance MUST always be calculated as `SUM(signed_amount_minor)` from the append-only `wallet_ledger_entries` table.
4. **APPEND-ONLY LEDGER.** Never `UPDATE` or `DELETE` old ledger rows to fix a balance or process a refund. Adjustments and refunds MUST append new signed rows (`RECONCILIATION_ADJUSTMENT`, `CASH_REFUND`).
5. **ONE EXPENSE EVENT FOR SPLIT PAYMENTS.** When a user pays a `$40.00` bill with `$20.00` cash + `$20.00` card, save **ONE** `FinancialEventEntity` for `4000L` (so budgets, envelopes, and duplicate checks see `$40.00`) and **ONE** linked `WalletLedgerEntryEntity` for `-2000L` (so Pocket Money only drops by `$20.00`).
6. **DO NOT BREAK EXISTING CODE.** Do not modify or remove existing 8-gear pipeline behavior (`DocumentPipelineOrchestrator`, `TinkStreamingFileEncryptor`, `BundleTrimmer`, `PostLlmSemanticValidator`, `AppDiagnosticDelegate`).
7. **NO DESTRUCTIVE MIGRATIONS.** Never call `fallbackToDestructiveMigration()` on the production Room database. Write an explicit Room `Migration(oldVersion, newVersion)`.
8. **NEVER BLOCK NEGATIVE CASH BALANCES.** If a user spends `$45.00` cash when Pocket Money only shows `$20.00`, allow the save (`-$25.00` expected balance) and trigger a non-blocking prompt to add cash.
9. **ALWAYS CHECK ENVELOPES ON FULL PURCHASE AMOUNT.** Every expense (`CASH`, `CARD`, or `SPLIT`) must still evaluate `EnvelopeRepository.evaluateEnvelopeImpact(categoryId, totalPurchaseMinor)` before committing and trigger `InterventionDialog` if the Envelope is exceeded.
10. **DO NOT GUESS FILE PATHS OR CLASS NAMES.** Inspect the repository first in Phase 0 and use the exact existing package names, Hilt modules, and Gradle module paths.

---

## PHASE 0: Discovery Only (DO NOT WRITE OR EDIT ANY CODE)

Inspect the SeaWeed codebase and locate the exact file paths, package names, and signatures for:
1. The Room `@Database` class and its current `version` number.
2. `Entities.kt` (specifically `FinancialEventEntity`, `CategoryEntity`, `EnvelopeEntity`).
3. `FinancialDocumentDao.kt` and the Hilt Database module providing DAOs.
4. `LocalCandidateGenerator.kt` and `StrictMoneyParser.kt`.
5. `DocumentPipelineOrchestrator.kt` and `AddTransactionViewModel.kt`.
6. `EnvelopeRepository` (or equivalent Envelope check class) and `InterventionDialog`.
7. The Home Screen Composable and Navigation 3 `NavEntryProvider`.

### 🛑 CHECKPOINT 0 (STOP HERE)
Print a compact Markdown table listing each of the 7 items above with its **exact file path**, **package name**, and **current Room DB version**.
Write: **"Phase 0 complete. Ready for approval to start Phase 1."** and STOP.

---

## PHASE 1: Pure Kotlin Domain Models & Deterministic Ledger Math (`:model` / `:domain`)

Create the pure Kotlin models and calculator in SeaWeed's `:model` (or domain) module. **Do NOT import Android classes (`android.*`) in this phase.**

### 1.1 Create `PocketMoneyModels.kt`
Implement these exact types:

```kotlin
enum class PaymentMethod {
    CASH,
    CARD,
    SPLIT
}

enum class WalletLedgerEntryType {
    OPENING_BALANCE,          // Signed >= 0; NOT counted as spending or monthly income
    CASH_ADDED_ATM,           // Signed > 0
    CASH_ADDED_OTHER,         // Signed > 0 (gift, cash income, transfer in)
    CASH_EXPENSE,             // Signed < 0
    CASH_TIP,                 // Signed < 0 (optional cash left on table)
    CASH_REFUND,              // Signed > 0 (refund returned as physical cash)
    CASH_REMOVED,             // Signed < 0 (cash moved out of wallet)
    RECONCILIATION_ADJUSTMENT // Signed != 0 (physicallyCounted - expected)
}

data class SplitPaymentAllocation(
    val totalPurchaseMinor: Long,
    val cashPortionMinor: Long,
    val cardPortionMinor: Long,
    val cashTipMinor: Long = 0L
) {
    init {
        require(totalPurchaseMinor >= 0L) { "totalPurchaseMinor must be >= 0" }
        require(cashPortionMinor >= 0L) { "cashPortionMinor must be >= 0" }
        require(cardPortionMinor >= 0L) { "cardPortionMinor must be >= 0" }
        require(cashTipMinor >= 0L) { "cashTipMinor must be >= 0" }
        require(cashPortionMinor + cardPortionMinor == totalPurchaseMinor) {
            "cashPortionMinor ($cashPortionMinor) + cardPortionMinor ($cardPortionMinor) must equal totalPurchaseMinor ($totalPurchaseMinor)"
        }
    }

    val totalCashOutflowMinor: Long get() = cashPortionMinor + cashTipMinor
}

data class WalletLedgerRecord(
    val entryId: String,
    val entryType: WalletLedgerEntryType,
    val signedAmountMinor: Long,
    val occurredAtEpochMs: Long
)

data class PocketMoneyPeriodSummary(
    val expectedBalanceMinor: Long,
    val cashAddedInPeriodMinor: Long,
    val cashSpentInPeriodMinor: Long,
    val purchaseCountInPeriod: Int
)

data class DetectedTenderResult(
    val suggestedMethod: PaymentMethod,
    val confidence: Float,
    val isAtmWithdrawalSlip: Boolean,
    val matchedTokens: List<String>,
    val evidenceIds: List<String>
)
```

### 1.2 Create `PocketMoneyCalculator.kt`
Implement pure deterministic functions:
1. `calculateExpectedBalanceMinor(entries: List<WalletLedgerRecord>): Long` -> returns `entries.sumOf { it.signedAmountMinor }`.
2. `calculateReconciliationDeltaMinor(expectedBalanceMinor: Long, physicallyCountedMinor: Long): Long` -> returns `physicallyCountedMinor - expectedBalanceMinor`.
3. `calculatePeriodSummary(allEntries: List<WalletLedgerRecord>, periodStartEpochMs: Long, periodEndEpochMs: Long): PocketMoneyPeriodSummary`:
   * `expectedBalanceMinor` = sum of `signedAmountMinor` across **allEntries**.
   * Filter `periodEntries` where `occurredAtEpochMs in periodStartEpochMs..periodEndEpochMs`.
   * `cashAddedInPeriodMinor` = sum of `signedAmountMinor` for `CASH_ADDED_ATM` and `CASH_ADDED_OTHER` (do **NOT** include `OPENING_BALANCE` or `CASH_REFUND`).
   * `cashSpentInPeriodMinor` = sum of `kotlin.math.abs(signedAmountMinor)` for `CASH_EXPENSE` and `CASH_TIP`, minus `CASH_REFUND` (floored at `0L`).
   * `purchaseCountInPeriod` = count of `CASH_EXPENSE` entries in `periodEntries`.

### 1.3 Write `PocketMoneyCalculatorTest.kt` (Mandatory — Minimum 10 Unit Tests)
Write JUnit tests verifying EVERY case below:
1. Empty ledger returns `0L`.
2. Opening balance `$100.00` (`10000L`) + ATM `$100.00` (`10000L`) - Grocery `$13.60` (`-1360L`) - Restaurant `$25.00` (`-2500L`) - Coffee `$4.50` (`-450L`) - Cash removed `$20.00` (`-2000L`) == `13690L` (`$136.90`).
3. Opening balance is excluded from `cashAddedInPeriodMinor` and `purchaseCountInPeriod`.
4. Split payment (`$40.00` total = `$20.00` cash + `$20.00` card) validates and yields `totalCashOutflowMinor == 2000L`.
5. Split payment with `$5.00` cash tip yields `totalCashOutflowMinor == 2500L`.
6. Invalid `SplitPaymentAllocation` (`cash + card != total` or negative values) throws `IllegalArgumentException`.
7. Reconciliation when expected is `$86.40` (`8640L`) and counted is `$76.40` (`7640L`) yields delta `-1000L`; appending `-1000L` brings balance to `7640L`.
8. Reconciliation when expected equals counted (`8640L == 8640L`) yields delta `0L`.
9. Cash refund (`+1000L`) increases expected balance and reduces `cashSpentInPeriodMinor`.
10. Negative balance (`2000L` opening - `4500L` expense) cleanly returns `-2500L` without throwing.

### 🛑 CHECKPOINT 1 (STOP HERE)
Run:
```bash
./gradlew :applications:seaweed:model:testDebugUnitTest --tests "*PocketMoneyCalculatorTest*"
```
Paste the exact test results (pass count / failures).
Write: **"Phase 1 complete. All 10+ calculator tests passed. Ready for approval to start Phase 2."** and STOP.

---

## PHASE 2: Gear 4 Tender & ATM Withdrawal Slip Detection (`LocalCandidateGenerator.kt`)

Add a pure deterministic method `detectPaymentTender(reconstructedLines: List<ReconstructedLine>, defaultMethod: PaymentMethod = PaymentMethod.CASH): DetectedTenderResult` to `LocalCandidateGenerator.kt` (and expose it on `LocalExtractionBundle`).

### 2.1 Strict Detection Rules (Watch Out for False Positives!)
1. **ATM Withdrawal Slip Detection:**
   * Match case-insensitive phrases: `\bATM\s+WITHDRAWAL\b`, `\bCASH\s+WITHDRAWAL\b`, `\bWITHDRAWAL\s+FROM\b`, `\bCASH\s+DISPENSED\b`.
   * If matched -> return `DetectedTenderResult(PaymentMethod.CASH, 0.95f, isAtmWithdrawalSlip = true, ...)`.
2. **Cash Tender Detection (Strict Word Boundaries!):**
   * Match ONLY whole-word/phrase tender indicators: `\bCASH\s+TEND(ERED)?\b`, `\bCHANGE\s+DUE\b`, `\bTENDERED\s+CASH\b`, `\bPAID\s+CASH\b`, or `\bCASH\b` on a line that ALSO contains a currency amount.
   * **CRITICAL NEGATIVE GUARD:** Do **NOT** trigger Cash on words like `CASHIER`, `CASHBACK`, `CASH BACK`, `NO CASH VALUE`, or `CASH REGISTER`.
3. **Card Tender Detection:**
   * Match case-insensitive tokens: `\bVISA\b`, `\bMASTERCARD\b`, `\bMASTER\s*CARD\b`, `\bAMEX\b`, `\bDISCOVER\b`, `\bDEBIT\b`, `\bCREDIT\s+CARD\b`, `\bAPPLE\s+PAY\b`, `\bGOOGLE\s+PAY\b`, `\bCONTACTLESS\b`, `\bCHIP\s+READ\b`, `\bAUTH\s*(CODE|#)\b`, or masked card patterns `(?:\*{4}|X{4})\s*\d{4}`.
4. **Resolution Priority:**
   * If BOTH Cash tender AND Card tender match -> `PaymentMethod.SPLIT` (`confidence = 0.85f`).
   * If ONLY Cash matches -> `PaymentMethod.CASH` (`confidence = 0.95f`).
   * If ONLY Card matches -> `PaymentMethod.CARD` (`confidence = 0.95f`).
   * If NEITHER matches -> `defaultMethod` (`confidence = 0.50f`).

### 2.2 Write `TenderDetectionTest.kt` (Mandatory — Minimum 8 Unit Tests)
Test all 8 scenarios:
1. Receipt with `"CASH TENDERED $20.00"` and `"CHANGE DUE $6.40"` -> `CASH`, `isAtmWithdrawalSlip = false`.
2. Receipt with `"VISA **** 4829 AUTH CODE 019283"` -> `CARD`.
3. Receipt with `"APPLE PAY CONTACTLESS"` -> `CARD`.
4. Receipt with BOTH `"CASH $20.00"` and `"MASTERCARD **** 1234 $20.00"` -> `SPLIT`.
5. Receipt with `"ATM WITHDRAWAL $100.00"` -> `CASH`, `isAtmWithdrawalSlip = true`.
6. Receipt with `"CASHIER: SARAH"` and `"NO CASH VALUE"` and `"VISA **** 9999"` -> MUST be `CARD` (NOT `SPLIT`!).
7. Receipt with `"CASHIER: JOHN"` and no card/cash payment line -> falls back to `defaultMethod` (`confidence = 0.50f`).
8. Existing receipt parsing tests in `:applications:seaweed:model` still pass with zero regressions.

### 🛑 CHECKPOINT 2 (STOP HERE)
Run:
```bash
./gradlew :applications:seaweed:model:testDebugUnitTest
```
Paste the exact test count and confirm 0 failures.
Write: **"Phase 2 complete. Tender detection and all existing model tests passed. Ready for approval to start Phase 3."** and STOP.

---

## PHASE 3: SQLCipher Room Schema, Explicit Migration & Atomic DAO

Update the Room database module discovered in Phase 0.

### 3.1 Add Two New `@Entity` Tables
1. `PocketMoneyWalletEntity` (`tableName = "pocket_money_wallets"`):
   * `@PrimaryKey @ColumnInfo(name = "wallet_id") val walletId: String = "default_wallet"`
   * `@ColumnInfo(name = "name") val name: String = "Pocket Money"`
   * `@ColumnInfo(name = "currency_code") val currencyCode: String = "USD"`
   * `@ColumnInfo(name = "currency_scale") val currencyScale: Int = 2`
   * `@ColumnInfo(name = "default_payment_method") val defaultPaymentMethod: String = "CASH"`
   * `@ColumnInfo(name = "ignore_coins_bills_only") val ignoreCoinsBillsOnly: Boolean = false`
   * `@ColumnInfo(name = "last_verified_balance_minor") val lastVerifiedBalanceMinor: Long? = null`
   * `@ColumnInfo(name = "last_verified_at_epoch_ms") val lastVerifiedAtEpochMs: Long? = null`
   * `@ColumnInfo(name = "created_at_epoch_ms") val createdAtEpochMs: Long`
   *(VERIFY: There is NO `current_balance_minor` column here!)*

2. `WalletLedgerEntryEntity` (`tableName = "wallet_ledger_entries"`):
   * `@PrimaryKey @ColumnInfo(name = "entry_id") val entryId: String`
   * `@ColumnInfo(name = "wallet_id", index = true) val walletId: String`
   * `@ColumnInfo(name = "entry_type") val entryType: String` (stores `WalletLedgerEntryType.name`)
   * `@ColumnInfo(name = "signed_amount_minor") val signedAmountMinor: Long`
   * `@ColumnInfo(name = "currency_code") val currencyCode: String`
   * `@ColumnInfo(name = "currency_scale") val currencyScale: Int`
   * `@ColumnInfo(name = "linked_event_id", index = true) val linkedEventId: String? = null`
   * `@ColumnInfo(name = "note") val note: String? = null`
   * `@ColumnInfo(name = "occurred_at_epoch_ms", index = true) val occurredAtEpochMs: Long`
   * `@ColumnInfo(name = "created_at_epoch_ms") val createdAtEpochMs: Long`
   * Add a `ForeignKey` from `wallet_id` -> `PocketMoneyWalletEntity.wallet_id` (`onDelete = ForeignKey.RESTRICT`).

3. Update `FinancialEventEntity`:
   * Add `@ColumnInfo(name = "payment_method", defaultValue = "'CASH'") val paymentMethod: String = "CASH"`.

### 3.2 Bump Room `@Database` Version & Write Explicit `Migration`
* Increment the `@Database` `version` by `+1` and add `PocketMoneyWalletEntity::class` and `WalletLedgerEntryEntity::class` to `entities`.
* Write an explicit `val MIGRATION_X_Y = object : Migration(X, Y)` that executes exact `CREATE TABLE IF NOT EXISTS` statements for `pocket_money_wallets` and `wallet_ledger_entries`, creates the indices, and runs `ALTER TABLE financial_events ADD COLUMN payment_method TEXT NOT NULL DEFAULT 'CASH'`.
* Register `MIGRATION_X_Y` in the Hilt Room database builder. **Do NOT use `fallbackToDestructiveMigration()`.**

### 3.3 Create `PocketMoneyDao.kt` & Bind in Hilt
Implement these exact DAO queries and `@Transaction` methods:
1. `observeWallet(walletId: String = "default_wallet"): Flow<PocketMoneyWalletEntity?>`
2. `observeExpectedBalanceMinor(walletId: String = "default_wallet"): Flow<Long>` ->
   `SELECT COALESCE(SUM(signed_amount_minor), 0) FROM wallet_ledger_entries WHERE wallet_id = :walletId`
3. `getExpectedBalanceMinorOnce(walletId: String = "default_wallet"): Long`
4. `observeAllLedgerEntries(walletId: String = "default_wallet"): Flow<List<WalletLedgerEntryEntity>>` (ordered by `occurred_at_epoch_ms DESC, created_at_epoch_ms DESC`)
5. `findPotentialDuplicateEvents(merchantNormalized: String, amountMinor: Long, eventDateIso: String): List<FinancialEventEntity>`
6. `@Transaction suspend fun createWalletWithOpeningBalance(wallet: PocketMoneyWalletEntity, openingBalanceMinor: Long, nowEpochMs: Long)` -> inserts wallet AND appends `OPENING_BALANCE` entry (with `signedAmountMinor = openingBalanceMinor`) AND sets `lastVerifiedBalanceMinor = openingBalanceMinor`, `lastVerifiedAtEpochMs = nowEpochMs`.
7. `@Transaction suspend fun recordExpenseAndCashDeduction(event: FinancialEventEntity, walletId: String, cashPortionMinor: Long, cashTipMinor: Long, nowEpochMs: Long)`:
   * Inserts **ONE** `FinancialEventEntity` (for the full purchase amount).
   * If `cashPortionMinor > 0L`: appends a `WalletLedgerEntryEntity` with `entryType = "CASH_EXPENSE"`, `signedAmountMinor = -cashPortionMinor`, `linkedEventId = event.eventId`.
   * If `cashTipMinor > 0L`: appends a `WalletLedgerEntryEntity` with `entryType = "CASH_TIP"`, `signedAmountMinor = -cashTipMinor`, `linkedEventId = event.eventId`.
8. `@Transaction suspend fun recordRefund(refundEvent: FinancialEventEntity, walletId: String, refundMethod: PaymentMethod, cashRefundMinor: Long, nowEpochMs: Long)`:
   * Inserts `refundEvent` (so budget reverses the expense).
   * ONLY if `refundMethod == PaymentMethod.CASH` and `cashRefundMinor > 0L`: appends `CASH_REFUND` with `signedAmountMinor = +cashRefundMinor`, `linkedEventId = refundEvent.eventId`.
9. `@Transaction suspend fun reconcileBalance(walletId: String, physicallyCountedMinor: Long, note: String?, nowEpochMs: Long): Long`:
   * Reads `expected = getExpectedBalanceMinorOnce(walletId)`.
   * Computes `delta = physicallyCountedMinor - expected`.
   * If `delta != 0L`: appends `RECONCILIATION_ADJUSTMENT` with `signedAmountMinor = delta`.
   * Updates `last_verified_balance_minor = physicallyCountedMinor` and `last_verified_at_epoch_ms = nowEpochMs` on `pocket_money_wallets`.
   * Returns `delta`.

### 3.4 Write `PocketMoneyDaoTest.kt` (Mandatory — Minimum 7 Database Tests)
Using an in-memory Room database (matching your existing DB test setup), test:
1. Creating wallet with `$100.00` opening balance sets `expectedBalanceMinor == 10000L` and `lastVerifiedBalanceMinor == 10000L`.
2. Pure Cash expense (`$13.60`) inserts 1 `FinancialEventEntity` (`1360L`) and drops balance to `8640L`.
3. Pure Card expense (`$40.00`) inserts 1 `FinancialEventEntity` (`4000L`) and leaves wallet balance unchanged (`8640L`).
4. Split payment (`$40.00` total = `$20.00` cash + `$20.00` card + `$3.00` cash tip) inserts **EXACTLY 1** `FinancialEventEntity` (`4000L`) and drops wallet balance by `2300L` (`-2000L` expense + `-300L` tip).
5. Cash refund (`$10.00`) increases wallet balance by `+1000L`; Card refund (`$10.00`) leaves wallet balance unchanged.
6. `reconcileBalance` when expected is `8640L` and counted is `7640L` appends a `-1000L` `RECONCILIATION_ADJUSTMENT` row (without modifying prior rows) and updates balance to `7640L`.
7. `findPotentialDuplicateEvents` matches an existing event with the same merchant, amount, and date.

### 🛑 CHECKPOINT 3 (STOP HERE)
Run the DB tests and verify debug compilation (to confirm KSP + Room schema generation succeed):
```bash
./gradlew :applications:seaweed:apps:mobile:assembleDebug
```
Plus run your `PocketMoneyDaoTest` command (JVM or connected test depending on module setup).
Paste the exact output.
Write: **"Phase 3 complete. Room entities, Migration, DAO, and DB tests verified. Ready for approval to start Phase 4."** and STOP.

---

## PHASE 4: Repository, Use Cases & 8-Gear / Envelope Wiring

### 4.1 Create `PocketMoneyRepository.kt`
Wrap `PocketMoneyDao`, `EnvelopeRepository`, and `PipelineGearLogger`:
* Expose `observeDashboardState(): Flow<PocketMoneyDashboardState>` combining wallet metadata, `expectedBalanceMinor`, current-month `PocketMoneyPeriodSummary`, recent ledger entries, and `isNegativeBalance: Boolean`.
* Expose `createWallet(openingBalanceMinor)`, `addCash(amountMinor, isAtm, note)`, `recordManualCashExpense(amountMinor, categoryId, merchantNote, userApprovedEnvelopeOverride)`, `commitScannedReceipt(output, paymentMethod, allocation, userApprovedEnvelopeOverride)`, `recordRefund(...)`, and `reconcileBalance(physicallyCountedMinor, note)`.
* **Envelope Check Rule:** Before writing ANY expense (`Manual` or `Scanned`), call `envelopeRepository.evaluateEnvelopeImpact(categoryId, totalPurchaseMinor)` using the **full purchase amount** (never just the cash portion). If `exceedsBoundary && !userApprovedEnvelopeOverride`, return `CommitResult.EnvelopeInterventionRequired(...)` without writing to the DB.
* **Duplicate Warning Rule:** Before committing a scanned receipt (unless `userIgnoredDuplicate == true`), call `findPotentialDuplicateEvents(...)`. If non-empty, return `CommitResult.DuplicateWarning(existingEvents)`.
* **Gear 8 Logging:** Emit a `PipelineGearLogger.d(PipelineGear.GEAR_8_DB_ENVELOPE, ...)` log on every wallet ledger commit showing `paymentMethod`, `cashDeltaMinor`, and `newExpectedBalanceMinor`.

### 4.2 Wire `AddTransactionViewModel.kt`
* Store `paymentMethod: PaymentMethod`, `cashPortionInput: String`, `cashTipInput: String`, and `isAtmWithdrawalSlip: Boolean` in the review UI state.
* When `DocumentPipelineOrchestrator` finishes, pre-populate `paymentMethod` from Gear 4's `DetectedTenderResult` (respecting the wallet's `defaultPaymentMethod` when confidence is low).
* If `isAtmWithdrawalSlip == true`, show an action to **Add Cash to Pocket Money** instead of creating an expense.
* Ensure negative wallet balances never block saving; emit a one-time UI event `WalletNegativeBalanceAlert(newBalanceMinor)` after saving.

### 4.3 Write `PocketMoneyRepositoryAndViewModelTest.kt` (Mandatory — Minimum 6 Unit Tests)
Test:
1. Split payment (`$40` total, `$20` cash, `$20` card) checks Envelope against **`4000L`**, triggers `EnvelopeInterventionRequired` if the Envelope only has `$30` left, and after override saves `4000L` expense + `-2000L` cash ledger entry.
2. ATM withdrawal slip routes to `CASH_ADDED_ATM` (`+amountMinor`) and does NOT touch spending budgets/envelopes.
3. Duplicate receipt returns `DuplicateWarning` before writing, and succeeds once `userIgnoredDuplicate = true`.
4. Spending more cash than the current wallet balance succeeds (does NOT fail or block) and emits negative balance state.
5. `StrictMoneyParser` rejects malformed manual inputs (e.g., `"12.345"` for USD) with a clean validation error instead of using `toDouble()`.
6. Card refund reverses budget without adding cash to Pocket Money.

### 🛑 CHECKPOINT 4 (STOP HERE)
Run:
```bash
./gradlew testDebugUnitTest --continue
```
Paste the exact test summary confirming 0 failures across the project.
Write: **"Phase 4 complete. Repository, Envelope integration, and ViewModel tests passed. Ready for approval to start Phase 5."** and STOP.

---

## PHASE 5: Jetpack Compose UI — Pocket Money Dashboard & Review Controls

Use `MaterialTheme.colorScheme` semantic tokens and `collectAsStateWithLifecycle()` everywhere. **Zero `toDouble()` calls in UI.**

### 5.1 Home Screen: Prominent `PocketMoneyDashboardCard`
Place this prominently at the top of the SeaWeed Home Screen:
* **If no wallet exists yet (First-Time Setup):** Show a clean setup card: *"How much physical cash is in your wallet right now?"* with a quick amount input + `"Start Tracking"` button.
* **If wallet exists:**
  * Visually dominant **Expected Wallet Balance** (formatted from `Long` minor units).
  * Subtitle: `"Expected cash • Last verified <date>"` (or `"Not physically verified yet"`).
  * **Negative Balance Banner** (only when `expectedBalanceMinor < 0`): calm inline banner *"Wallet is -$X. Added cash recently?"* with a 1-tap `"Add Cash"` button.
  * Monthly stats strip: `Cash Added`, `Cash Spent`, `Purchases`.
  * **5 Quick Action Buttons:**
    1. **Scan Receipt** -> opens existing 8-gear camera flow with default payment method = `CASH`.
    2. **Manual Expense** -> opens a fast **numpad-first** bottom sheet (Amount + 1-tap Category chips + optional Merchant note + Save).
    3. **Add Money** -> opens bottom sheet (Amount + source chips: `ATM Withdrawal` / `Received Cash` + optional note).
    4. **Count & Sync** -> opens Adjust Balance sheet (*"How much cash is physically in your wallet right now?"* -> live preview of adjustment delta e.g. `-$10.00 adjustment` -> Confirm).
    5. **History** -> navigates to `PocketMoneyHistoryScreen` showing the full append-only ledger with type badges (`Opening`, `ATM`, `Expense`, `Tip`, `Refund`, `Adjustment`).

### 5.2 Receipt Review Screen Additions
Add to the existing receipt confirmation UI:
* Segmented selector: `[ Cash | Card | Split ]` (pre-selected by Gear 4 tender detection).
* When `Split` is selected: Cash Portion input with auto-calculated Card Remainder (`totalMinor - cashMinor`).
* Optional `+ Cash Tip` toggle/input.
* If `isAtmWithdrawalSlip == true`: prominent card *"ATM Withdrawal Detected — Add $X to Pocket Money?"*.
* If duplicate receipt detected: clear warning banner with *"Cancel"* and *"Save Anyway"*.
* Existing `InterventionDialog` remains wired for Envelope overages.

### 🛑 CHECKPOINT 5 (FINAL VERIFICATION)
Run ALL FOUR commands below and paste their exact output:
```bash
./gradlew :applications:seaweed:model:testDebugUnitTest
./gradlew testDebugUnitTest --continue
./gradlew :applications:seaweed:apps:mobile:lintDebug
./gradlew :applications:seaweed:apps:mobile:assembleDebug
```
Provide a **Final Verification Matrix** listing:
- Every file created or modified.
- Exact test count passed for `PocketMoneyCalculatorTest`, `TenderDetectionTest`, `PocketMoneyDaoTest`, and `PocketMoneyRepositoryAndViewModelTest`.
- Explicit confirmation (`YES/NO`) for all 10 Non-Negotiable Rules.