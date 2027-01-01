# SeaWeed — Wallet & Bill Denomination Tracker
## Feature Specification: Real-Time Cash Inventory, Bill Breakdown & Lost-Money Detection

**Feature:** Physical Wallet & Bill Denomination Tracker (extends [Pocket Money](./PocketMoney.md))  
**Product:** SeaWeed (`applications/seaweed`)  
**Status:** Proposed Feature Specification (`v1.1` Roadmap)  
**Core Promise:** Know the exact total *and* the exact bills inside your physical wallet at all times—and immediately spot if money went missing during the day.

---

## 1. Overview & Problem Statement

Digital banking apps track card swipes down to the cent, yet physical cash remains a blind spot once withdrawn from an ATM:

1. **Invisible Wallet Balance:** Users withdraw \$100, make three or four cash purchases across the day, and lose track of whether they have \$42 or \$22 left before opening their wallet at a register.
2. **Unknown Bill Denominations:** Knowing you have "\$43.00" is only half the story in real life. Do you have **two \$20s and three \$1s** (great for a \$3 cash tip or vending machine), or **didn't break a \$50**?
3. **Silent Cash Leakage ("Did I Lose Money?"):** Most days people don't lose cash—but when a \$10 bill drops out of a pocket, a cashier gives change for a \$10 instead of a \$20, or a small cash purchase goes unlogged, people are left guessing with an uneasy feeling that their wallet feels lighter than it should.

**Wallet & Bill Denomination Tracker** upgrades SeaWeed's [Pocket Money](./PocketMoney.md) concept from a single cash counter into an **append-only, denomination-aware physical wallet ledger**:
* Always displays **how much cash** you are carrying right now.
* Tracks **which exact bills (and optional coins)** are currently in your wallet (`$100`, `$50`, `$20`, `$10`, `$5`, `$2`, `$1`).
* Pinpoints **cash discrepancies and lost money** between verified wallet check-ins so users have peace of mind (confirming \$0.00 lost, or isolating *when* and *which bill* disappeared).

---

## 2. Core User Stories

| ID | User Story | Value |
| :--- | :--- | :--- |
| **US-1** | *As a user, I want to see my current wallet cash total on the Home screen at a glance* so I always know how much physical cash I can spend without opening my wallet. | Instant cash awareness |
| **US-2** | *As a user, I want to see the exact bill breakdown in my wallet (e.g., `2 × $20`, `1 × $10`, `1 × $5`, `3 × $1`)* so I know if I have small bills for tips, parking, transit, or splitting a check. | Denomination readiness |
| **US-3** | *As a user paying with cash, I want SeaWeed to automatically deduct the bill(s) I handed over and add the change bills I got back* (with 1-tap override) so my bill inventory stays accurate effortlessly. | Low-friction bill tracking |
| **US-4** | *As a user, I want to do a 10-second bill count at the end of the day (or anytime)* and immediately see whether my physical wallet matches my recorded transactions—or if money was lost/short-changed between specific transactions. | Lost-money & short-change detection |
| **US-5** | *As a user who drops coins into a jar at home, I want a "Bills-Only Mode"* where change under \$1.00 is automatically swept out of my active wallet count so I never have to count pennies. | Practical everyday usability |

---

## 3. Feature Capabilities

### 3.1 Live Wallet Summary & Visual Bill Stack
Positioned on the SeaWeed Home screen and dedicated Wallet view:
* **Expected Wallet Balance:** Visually dominant minor-unit balance formatted via `SeaweedMoney` (e.g., **\$58.00**).
* **Bill Inventory Strip:** Compact denomination pills showing only non-zero bills currently held:
  * Example: `[ $20 × 2 ]  [ $10 × 1 ]  [ $5 × 1 ]  [ $1 × 3 ]` (+ optional `Coins: $0.65`).
* **Verification Peace-of-Mind Badge:**
  * **Verified State:** `"100% Accounted For • Verified Today, 8:30 AM"`
  * **Unverified Drift Hint:** `"4 cash transactions since last count • Tap to verify"`

### 3.2 Supported USD Denominations & "Bills-Only Mode"
All denominations are represented strictly in integer minor units (`Long` cents)—zero floating-point math:

| Category | Denomination | Minor Units (`Long`) | Default Visibility |
| :--- | :--- | ---: | :--- |
| **Standard Bills** | \$100, \$50, \$20, \$10, \$5, \$1 | `10000`, `5000`, `2000`, `1000`, `500`, `100` | Always shown |
| **Optional / Rare Bill** | \$2 | `200` | Collapsed unless count > 0 or toggled on |
| **Coins** | \$0.25, \$0.10, \$0.05, \$0.01 (plus \$1.00 / \$0.50 coins) | `25`, `10`, `5`, `1` (`100`, `50`) | Controlled by **Coin Tracking Mode** |

**Coin Tracking Modes (User Preference):**
1. **Exact Bills + Coins:** Tracks both paper bills and coins (`$58.40` = `$58` in bills + `1×25¢, 1×10¢, 1×5¢`).
2. **Whole Bills + Pooled Change:** Tracks individual paper bills (`$100`..`$1`) and groups all coins into a single `"Loose Change"` bucket (`40¢`) so users never tap individual nickels/pennies.
3. **Bills-Only Mode (Auto Coin-Jar Sweep):** When a \$13.60 purchase is paid with a \$20 bill, the wallet adds **\$6.00 in bills** (`1×$5 + 1×$1`) and automatically logs the remaining `40¢` as `COIN_JAR_SWEEP` so the wallet strictly reflects paper bills.

### 3.3 Smart Tender & Change Engine (How Bill Counts Stay Accurate Automatically)
Users should **not** have to manually enter every bill on every purchase. When recording a cash transaction (manual or via SeaWeed's 8-Gear Receipt Scanner):

1. **Receipt OCR Tender Extraction (Gear 4):**
   * If the receipt contains `CASH TENDERED $20.00` and `CHANGE DUE $6.40`, SeaWeed pre-fills the exact tender (`2000L`) and change (`640L`).
2. **Inventory-Aware Tender Suggestion (Manual Cash Purchase):**
   * If the user logs a **\$13.60** cash purchase and currently holds `[ $20 × 2, $5 × 1, $1 × 2 ]`, SeaWeed knows they cannot pay exact bills (`$5 + $2 = $7 < $13.60`), so it automatically selects **Tendered: `1 × $20` (\$20.00)** → **Change Back: \$6.40**.
   * If the user holds `[ $10 × 1, $5 × 1, $20 × 1 ]`, SeaWeed prioritizes the smallest sufficient combination (`1 × $10 + 1 × $5` = \$15.00 → Change: \$1.40) and offers alternative 1-tap chips (`Paid with $20`).
3. **Greedy Canonical Change Breakdown (with 1-Tap Swap):**
   * Change of **\$6.00** in bills defaults to canonical greedy change: `1 × $5` + `1 × $1`.
   * If the cashier handed back six \$1 bills instead, a single **"Swap \$5 → 5×\$1"** chip adjusts the denomination delta without changing the transaction total.

### 3.4 ATM Withdrawals & Adding Cash
When adding cash (`CASH_ADDED_ATM` or `CASH_ADDED_OTHER`), SeaWeed proposes common bill mixes for 1-tap confirmation:
* Example for **+\$100.00 ATM Withdrawal**:
  * Preset A (Default): `5 × $20`
  * Preset B: `4 × $20 + 1 × $10 + 2 × $5`
  * Preset C: `2 × $50`
  * Custom stepper (`+` / `-` per bill)

### 3.5 Lost-Money & Discrepancy Detection ("Count & Reconcile")
This directly answers the question: *"Did I lose money or get short-changed somewhere today?"*

```mermaid
flowchart TD
    A["Tap 'Count My Wallet'"] --> B["Enter current bill counts (+/- per bill)"]
    B --> C{"Counted Total == Expected Total?"}
    C -- "Exact Match" --> D{"Bill Denominations Match?"}
    D -- "Yes" --> E["Verified: $0.00 Lost (100% Accounted For)"]
    D -- "Total matches, bills differ" --> F["Silent Bill-Mix Sync (e.g. broke a $20 into four $5s)"]
    C -- "Counted < Expected (Shortfall)" --> G["Discrepancy Inspector: Missing $X.XX"]
    C -- "Counted > Expected (Surplus)" --> H["Surplus Detected: +$X.XX unlogged cash in"]
    G --> I["Show Exact Missing Bills + Timeline Since Last Check-In"]
    I --> J["Option 1: Log Forgotten Cash Expense"]
    I --> K["Option 2: Record as Lost / Short-Changed Cash"]
```

#### What the Discrepancy Inspector Shows
When expected cash and counted cash diverge, SeaWeed gives actionable clarity rather than overwriting the number silently:
1. **Denomination Diff:**
   * Expected: `2 × $20`, `1 × $10`, `1 × $5`, `3 × $1` (**\$58.00**)
   * Counted: `1 × $20`, `1 × $10`, `1 × $5`, `3 × $1` (**\$38.00**)
   * **Diagnosis:** *"Missing **\$20.00** (specifically `1 × $20` bill)."*
   * Or if expected \$58.00 (`1×$10, 1×$5, 3×$1`...) and counted \$48.00 (`0×$10, 1×$5, 3×$1`...): *"Missing **\$10.00** (`1 × $10` bill) — possible unlogged purchase or \$10 short-change when breaking a \$20."*
2. ** narrowed Time & Transaction Window:**
   * Lists only the window between **Last Verified Count** (e.g., *9:00 AM — Verified \$80.00*) and **Now** (*6:15 PM*), alongside the cash transactions logged during that window (*11:30 AM Corner Deli -\$12.00*, *3:10 PM Parking -\$10.00*).
   * Helps the user immediately recall: *"Oh! I spent \$20 cash at the farmers market at 1:00 PM!"* vs. *"I really was short-changed / dropped a \$20."*
3. **Clean Resolution Options:**
   * **Log Forgotten Purchase:** Opens Add Transaction pre-filled with `\$20.00` (`PaymentMethod.CASH`), deducting the missing `1 × $20` bill cleanly into a budget category (`Groceries`, `Dining`, etc.).
   * **Mark as Lost / Unaccounted Cash:** Appends a signed `RECONCILIATION_ADJUSTMENT` (`-2000L`, reason = `LOST_OR_SHORTCHANGED`) to the wallet ledger so the wallet immediately matches reality while preserving an honest audit trail.
4. **Peace-of-Mind Integrity Metric:**
   * Tracks **"Cash Integrity Rate"** over 30/90 days (e.g., *"99.4% cash accounted for • \$0.00 lost this month • 12 verified check-ins"*). Most users rarely lose cash, and seeing a streak of `\$0.00 lost` builds confidence and financial calm.

---

## 4. Technical Architecture & Data Design

Designed to adhere strictly to SeaWeed's production standards established in `v1.0.0`:

### 4.1 Non-Negotiable Financial Invariants
1. **Integer Minor Units Only (`SeaweedMoney`):** Every amount, bill value, and discrepancy delta is stored and computed as `Long` minor units (`$20.00` = `2000L`). Zero `Double` or `Float` arithmetic.
2. **Ledger-Derived State (No Mutable Balance Column):**
   * Total expected wallet balance = `SUM(signed_amount_minor)` across `wallet_ledger_entries`.
   * Expected quantity of each denomination (e.g., `$20` bill = `2000L`) = `SUM(signed_count)` across `wallet_denomination_deltas` for `denomination_minor = 2000`.
   * Physical inventory invariant: For every ledger entry where bill tracking is active, `SUM(denomination_minor * signed_count) == signed_amount_minor`.
3. **Non-Destructive Room Migration (`MIGRATION_3_4`):**
   * Bumps `SeaweedDatabase` from `version = 3` to `version = 4` with exported Room JSON schema (`4.json`) and Robolectric migration verification in `SeaweedMigrationsAndDaoTest`.
4. **Envelope & Budget Separation:**
   * Budgets and `InterventionFlowOrchestrator` envelopes evaluate the **full purchase amount** (`CASH`, `CARD`, or `SPLIT`).
   * Only the **physical cash portion** mutates the wallet ledger and bill denomination counts.

### 4.2 Proposed Domain Models (`:applications:seaweed:model`)
Extends existing `PocketMoneyModels.kt` and `PocketMoneyCalculator.kt`:

```kotlin
enum class UsdDenomination(
    val minorValue: Long,
    val label: String,
    val isBill: Boolean,
    val isCommon: Boolean = true
) {
    BILL_100(10_000L, "$100", isBill = true),
    BILL_50(5_000L, "$50", isBill = true),
    BILL_20(2_000L, "$20", isBill = true),
    BILL_10(1_000L, "$10", isBill = true),
    BILL_5(500L, "$5", isBill = true),
    BILL_2(200L, "$2", isBill = true, isCommon = false),
    BILL_1(100L, "$1", isBill = true),
    COIN_25(25L, "25¢", isBill = false),
    COIN_10(10L, "10¢", isBill = false),
    COIN_5(5L, "5¢", isBill = false),
    COIN_1(1L, "1¢", isBill = false);
}

enum class CoinTrackingMode {
    EXACT_BILLS_AND_COINS,
    BILLS_AND_POOLED_CHANGE,
    BILLS_ONLY_AUTO_SWEEP
}

enum class DiscrepancyReason {
    UNACCOUNTED_LOSS,
    SUSPECTED_SHORT_CHANGE,
    FOUND_UNLOGGED_CASH,
    BILL_EXCHANGE_REBALANCE
}

data class WalletBillInventory(
    val countsByDenominationMinor: Map<Long, Int>,
    val pooledChangeMinor: Long = 0L
) {
    val totalBillsMinor: Long
        get() = countsByDenominationMinor.entries.sumOf { (denom, count) -> denom * count }

    val totalBalanceMinor: Long
        get() = totalBillsMinor + pooledChangeMinor
}

data class CashTenderPlan(
    val purchaseCashMinor: Long,
    val tenderedBills: Map<Long, Int>,     // Bills handed to cashier (positive counts)
    val changeReceived: Map<Long, Int>,    // Bills/coins returned by cashier (positive counts)
    val coinJarSweepMinor: Long = 0L       // Non-zero in BILLS_ONLY_AUTO_SWEEP mode
)

data class WalletDiscrepancyReport(
    val expectedInventory: WalletBillInventory,
    val countedInventory: WalletBillInventory,
    val netDeltaMinor: Long,                      // Negative = missing/lost money; Positive = surplus
    val denominationDiffs: Map<Long, Int>,        // e.g., {2000L -> -1} means missing one $20 bill
    val lastVerifiedAtEpochMs: Long?,
    val cashTransactionsSinceLastVerify: Int
)
```

### 4.3 Proposed Room Schema Additions (`:applications:seaweed:database` v4)

1. **`pocket_money_wallets`** — Wallet configuration & last verified checkpoint:
   * `wallet_id` (`TEXT PRIMARY KEY`, default `"default_wallet"`)
   * `name` (`TEXT NOT NULL`, default `"My Wallet"`)
   * `currency_code` (`TEXT NOT NULL`, default `"USD"`)
   * `coin_tracking_mode` (`TEXT NOT NULL`, default `"BILLS_AND_POOLED_CHANGE"`)
   * `last_verified_balance_minor` (`INTEGER`)
   * `last_verified_at_epoch_ms` (`INTEGER`)
   * `created_at_epoch_ms` (`INTEGER NOT NULL`)

2. **`wallet_ledger_entries`** — Append-only cash event log:
   * `entry_id` (`TEXT PRIMARY KEY`)
   * `wallet_id` (`TEXT NOT NULL`, FK → `pocket_money_wallets.wallet_id`)
   * `entry_type` (`TEXT NOT NULL`: `OPENING_BALANCE`, `CASH_ADDED_ATM`, `CASH_ADDED_OTHER`, `CASH_EXPENSE`, `CASH_TIP`, `CASH_REFUND`, `CASH_REMOVED`, `COIN_JAR_SWEEP`, `BILL_EXCHANGE`, `RECONCILIATION_ADJUSTMENT`)
   * `signed_amount_minor` (`INTEGER NOT NULL`)
   * `discrepancy_reason` (`TEXT`, nullable — populated on `RECONCILIATION_ADJUSTMENT`)
   * `linked_transaction_id` (`INTEGER`, nullable, indexed — links to `transactions.id`)
   * `note` (`TEXT`, nullable)
   * `occurred_at_epoch_ms` (`INTEGER NOT NULL`, indexed)
   * `created_at_epoch_ms` (`INTEGER NOT NULL`)

3. **`wallet_denomination_deltas`** — Append-only bill/coin movements per ledger entry:
   * `id` (`INTEGER PRIMARY KEY AUTOINCREMENT`)
   * `entry_id` (`TEXT NOT NULL`, indexed, FK → `wallet_ledger_entries.entry_id` `ON DELETE CASCADE`)
   * `wallet_id` (`TEXT NOT NULL`, indexed)
   * `denomination_minor` (`INTEGER NOT NULL` — e.g., `2000` for `$20`, or `1` for pooled change cent unit)
   * `signed_count` (`INTEGER NOT NULL` — e.g., `-1` for handing over a `$20`, `+1` for receiving a `$5`)

4. **`transactions` table extension (`ALTER TABLE`)**:
   * `payment_method` (`TEXT NOT NULL DEFAULT 'CARD'` for historical rows so existing users' prior ledger items don't retroactively invent a negative cash balance; configurable default for new entries).

### 4.4 Backup, Restore & Wear OS Integration
* **Data Management (`SeaweedDataManagementService`):**
  * Extend JSON backup schema to export and restore `pocket_money_wallets`, `wallet_ledger_entries`, and `wallet_denomination_deltas`.
  * Include wallet tables in **Settings → Delete All Local Data** full reset.
  * Zero cloud storage—100% local-first privacy, requiring **zero** changes to Google Play Data Safety declarations.
* **Wear OS Companion (`:applications:seaweed:apps:wear`):**
  * Optional Wallet Glance card on Wear Home showing current cash total (`$58.00`) and compact bill pills (`2×$20 • 1×$10 • 1×$5 • 3×$1`), plus a `Cash / Card` toggle on Wear Quick Log.

---

## 5. Phased Implementation Plan

| Phase | Scope | Key Deliverables & Verification |
| :--- | :--- | :--- |
| **Phase 1: Domain & Denomination Math (`:model`)** | Extend `PocketMoneyModels.kt` & `PocketMoneyCalculator.kt` with `UsdDenomination`, `WalletBillInventory`, `SmartTenderPlanner` (bill selection + greedy change + coin-sweep), and `DiscrepancyAnalyzer`. | Unit tests covering bill selection from constrained wallets, exact change, split tender, and missing-bill discrepancy reports. |
| **Phase 2: Room v4 Schema & DAO (`:database`)** | Add `PocketMoneyWalletEntity`, `WalletLedgerEntryEntity`, `WalletDenominationDeltaEntity`, `PocketMoneyDao`, and `MIGRATION_3_4` + exported `4.json`. | Robolectric `MIGRATION_3_4` test preserving v3 data + atomic DAO tests for tender/change deltas and reconciliation. |
| **Phase 3: Repository, Backup & OCR Tender (`:data` & `:model`)** | Implement `WalletRepository`, Gear 4 `CASH TENDERED` / `CHANGE DUE` detection in `LocalCandidateGenerator`, and JSON backup/restore/wipe integration in `SeaweedDataManagementService`. | Repository & backup round-trip unit tests. |
| **Phase 4: Mobile Compose UI (`:apps:mobile`)** | Add Home `WalletSummaryCard` with live bill stack, `AddCashSheet` (with ATM bill presets), `CashTenderSelector` in `AddTransactionUiRoute`, and `CountMyWalletSheet` with the Lost-Money Discrepancy Inspector. | Compose preview checks, `lintRelease`, and physical-device E2E verification. |
| **Phase 5: Wear OS Wallet Glance (`:apps:wear`)** | Display wallet balance & bill pills on Wear OS and wire `Cash` option into Wear Quick Log. | Wear unit tests & `bundleRelease` verification. |
