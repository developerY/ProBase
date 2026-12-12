# SeaWeed — Pocket Money
## Product Concept & Feature Specification

**Feature:** Pocket Money  
**Product:** SeaWeed Financial App  
**Core Concept:** Know how much physical cash you have in your wallet at all times.

---

# 1. The Idea

Pocket Money is a central feature of SeaWeed that allows users to track the actual amount of physical cash they are carrying.

Most financial applications focus on bank accounts, credit cards, and digital transactions. However, many people still use physical cash for everyday purchases.

The problem is simple:

**You withdraw cash, put it in your wallet, spend it throughout the day, and eventually have no idea how much money is left.**

Pocket Money solves this problem by creating a digital representation of the user's physical wallet.

The user tells SeaWeed how much cash they have. Whenever they make a purchase, they photograph the receipt. SeaWeed uses OCR and AI to identify the purchase, categorize the expense, update the appropriate budget, and deduct the amount from the wallet balance.

The result is a continuously updated estimate of how much physical cash remains.

### The fundamental promise

**Your phone becomes the financial record of your physical wallet.**

No bank connection is required. No manual spreadsheet is needed. No complicated transaction entry is necessary.

Just add cash, photograph receipts, and let SeaWeed manage the accounting.

---

# 2. How It Works

The core experience consists of three simple steps.

## Step 1: Set Your Pocket Money

When the user first activates Pocket Money, SeaWeed asks how much physical cash they currently have.

For example:

- $100 in the wallet.
- $50 in the wallet.
- $250 in the wallet.

The user enters the amount and confirms.

SeaWeed creates an opening balance of $100.

This becomes the starting point of the Pocket Money ledger.

The user can also add cash later, including:
- Cash withdrawn from an ATM.
- Cash received from someone.
- Cash received as income.
- Cash transferred from another source.

Every addition increases the wallet balance.

## Step 2: Photograph a Receipt

After making a purchase, the user opens SeaWeed and takes a picture of the receipt.

SeaWeed processes the image using OCR and AI.

The system extracts relevant information:

| Information | Example |
|---|---|
| Merchant | Local Grocery Store |
| Date | December 12, 2026 |
| Subtotal | $12.00 |
| Tax | $1.60 |
| Total | $13.60 |
| Category | Groceries |
| Payment method | Cash |

The AI determines the appropriate spending category.

Examples of categories:
- Groceries
- Restaurants
- Transportation
- Entertainment
- Shopping
- Health
- Personal Care
- Household
- Travel
- Other

The system then prepares a transaction.

The user can review the extracted information and correct anything that is inaccurate.

## Step 3: Deduct the Purchase

Once the purchase is confirmed, SeaWeed performs two financial operations:

**A. Update the appropriate budget.**

For example, add $13.60 to the Groceries spending category.

**B. Update Pocket Money.**

Deduct $13.60 from the physical wallet balance.

Example:

| Transaction | Amount |
|---|---:|
| Opening wallet balance | $100.00 |
| Grocery purchase | -$13.60 |
| Remaining pocket money | **$86.40** |

The wallet balance immediately becomes $86.40.

The user now knows how much cash should be in their wallet.

---

# 3. The Pocket Money Dashboard

Pocket Money should be a prominent feature on the SeaWeed home screen.

It should not be buried inside the budgeting section.

The dashboard should provide an immediate understanding of the user's cash position.

### Primary display

**Current Wallet Balance**

This is the most important number.

The dashboard should show:

- Current cash balance.
- Total cash added.
- Total cash spent.
- Recent transactions.
- An option to add cash.
- An option to record a cash expense.
- An option to photograph a receipt.

### Example dashboard

| Item | Amount |
|---|---:|
| Current balance | $86.40 |
| Cash added this month | $300.00 |
| Cash spent this month | $213.60 |
| Number of purchases | 14 |

The current balance should be visually dominant.

### Quick actions

1. **Add Money** — Record cash added to the wallet.
2. **Scan Receipt** — Photograph a receipt and process the purchase.
3. **Manual Expense** — Record a purchase without a receipt.
4. **Adjust Balance** — Correct the wallet balance after physically counting the cash.
5. **View History** — See all wallet transactions.

---

# 4. Receipt Intelligence: OCR + AI

Receipt processing is what makes Pocket Money convenient.

The goal is to eliminate manual expense entry.

The user should not have to type the merchant, purchase amount, date, or spending category.

The system should extract this information automatically.

### Receipt processing pipeline

**Stage 1: Image Capture**

The user photographs the receipt using the SeaWeed camera interface.

**Stage 2: OCR Processing**

OCR extracts the receipt text.

It should identify:
- Merchant name.
- Purchase date.
- Line items when available.
- Subtotal.
- Tax.
- Discounts.
- Final total.

**Stage 3: AI Classification**

AI analyzes the extracted text and determines:
- Merchant identity.
- Purchase type.
- Appropriate budget category.
- Potential duplicate transactions.
- Whether the receipt contains multiple spending categories.

**Stage 4: Transaction Validation**

SeaWeed validates the extracted purchase total.

The system must distinguish between:
- Subtotal.
- Tax.
- Tips.
- Discounts.
- Final amount paid.

The actual amount deducted must reflect the amount paid, not simply the subtotal.

**Stage 5: Financial Updates**

After confirmation:
- Create the expense transaction.
- Update the appropriate category budget.
- Deduct the cash portion from Pocket Money.
- Save the receipt and transaction relationship.

### Important principle

AI identifies and classifies transactions.

The financial calculations themselves must be deterministic.

AI must never independently calculate or modify the wallet balance.

---

# 5. Payment Method Intelligence

An important consideration is that a receipt does not always tell us whether the user paid with cash, a debit card, or a credit card.

SeaWeed must account for this.

The system should support three payment methods.

### Cash

The purchase is deducted from Pocket Money and added to the appropriate spending category.

### Card

The purchase is added to the appropriate spending category but does not change Pocket Money.

### Split Payment

The user pays part of the purchase with cash and part with a card.

Only the cash portion is deducted from Pocket Money.

### Example

A restaurant bill is $40.

The user pays:
- $20 cash.
- $20 credit card.

SeaWeed records:

| Account | Transaction |
|---|---:|
| Restaurant budget | +$40 expense |
| Pocket Money | -$20 cash |
| Credit card spending | $20 |

This prevents double-counting and keeps the wallet balance accurate.

### Default behavior

Pocket Money should remember the user's preferred payment method.

For users who primarily use cash, Cash can be the default for receipts submitted through Pocket Money.

The payment method must remain editable before a transaction is finalized.

---

# 6. Pocket Money and Budget Integration

Pocket Money is not intended to replace the SeaWeed budgeting system.

It is an additional layer that works alongside it.

The budget tracks what the user spends.

Pocket Money tracks how much physical cash the user has remaining.

These are two different financial measurements.

### Example

Suppose the user has a monthly restaurant budget of $300.

They make three purchases:

| Purchase | Payment | Amount |
|---|---|---:|
| Restaurant A | Cash | $25 |
| Restaurant B | Card | $40 |
| Restaurant C | Cash | $15 |
| Total restaurant spending | | $80 |

The restaurant budget increases by $80.

However, Pocket Money only decreases by $40.

This distinction is critical.

**Every purchase updates the budget, but only cash purchases update the physical wallet.**

This gives SeaWeed a more complete picture of spending.

---

# 7. Adding Cash to Pocket Money

Users need to be able to increase their wallet balance.

There are several scenarios.

### ATM Withdrawal

The user withdraws $100 from an ATM and puts it in their wallet.

They select Add Money and enter $100.

Pocket Money increases by $100.

### Receiving Cash

Someone gives the user $20.

They add $20 to Pocket Money.

### Moving Cash Between Wallets

A user may keep money in different places.

For example:
- Main wallet.
- Travel wallet.
- Emergency cash.

The initial implementation can support one wallet, with multiple wallets as a future enhancement.

### Opening Balance

When initially setting up Pocket Money, the user enters the amount currently in their wallet.

This is recorded as an opening balance, rather than an expense or income transaction.

---

# 8. Manual Cash Purchases

Not every purchase comes with a receipt.

SeaWeed should allow users to record a purchase manually.

For example:

The user buys a coffee for $4.50 from a small vendor.

There is no receipt.

They open Pocket Money and select Manual Expense.

They enter:
- Amount: $4.50.
- Category: Restaurants.
- Merchant: Optional.
- Payment method: Cash.

SeaWeed deducts $4.50 and updates the budget.

This makes Pocket Money useful even when receipt photography is not possible.

---

# 9. Refunds and Corrections

Real-world financial transactions are not always final.

SeaWeed must support corrections.

### Refunds

Suppose the user buys something for $30 cash and later receives a $10 cash refund.

Pocket Money increases by $10.

The budget should also reverse the corresponding refunded expense.

If the refund is returned to a card, it should not affect Pocket Money.

### Incorrect Receipt

Suppose OCR extracts $18.50, but the actual receipt total is $13.50.

The user can edit the amount before confirmation.

### Duplicate Receipts

SeaWeed should detect potential duplicate receipts using:
- Merchant.
- Date.
- Total amount.
- Receipt image similarity.

The user should be warned before recording a duplicate transaction.

### Balance Correction

Sometimes users forget to record purchases.

For example, SeaWeed believes the wallet contains $86.40, but the user counts only $76.40.

They can select Adjust Balance and enter $76.40.

SeaWeed records a $10 reconciliation adjustment.

The adjustment should be retained in the ledger for financial auditing.

It should not silently overwrite the previous transaction history.

---

# 10. Financial Accuracy and Ledger Design

The wallet balance must be calculated from a transaction ledger.

It should never be maintained as an independently edited number.

### Basic formula

**Current Pocket Money = Opening Balance + Cash Added + Cash Refunds - Cash Expenses - Cash Removed ± Adjustments**

Example:

| Transaction | Amount |
|---|---:|
| Opening balance | +$100.00 |
| ATM withdrawal | +$100.00 |
| Grocery purchase | -$13.60 |
| Restaurant purchase | -$25.00 |
| Coffee purchase | -$4.50 |
| Cash removed | -$20.00 |
| Current balance | **$136.90** |

Every change should generate a ledger transaction.

This provides:
- A complete financial history.
- The ability to reverse mistakes.
- Accurate balance reconstruction.
- Auditability.
- Offline transaction support.

All monetary values should use integer minor units (cents), not floating-point arithmetic.

---

# 11. Handling Physical Cash vs. Digital Records

There is an important distinction between the amount SeaWeed calculates and the amount physically inside the wallet.

SeaWeed cannot automatically see the physical cash.

It knows what should be there based on recorded transactions.

Therefore, the dashboard should represent the **expected wallet balance**.

For example:

- Expected balance: $86.40.
- Last physically verified balance: $86.40.
- Last verification: December 12.

If the user forgets to record a purchase, the expected balance will differ from the physical balance.

The balance adjustment and reconciliation functionality solves this.

An optional reminder could periodically ask users to count their wallet and confirm their balance.

---

# 12. Privacy and Offline-First Architecture

Pocket Money should fit SeaWeed's local-first financial architecture.

Wallet information and transaction history should be stored locally.

The application should not require a bank connection.

### Recommended architecture

| Component | Responsibility |
|---|---|
| Camera | Receipt photography |
| Local OCR | Text extraction |
| AI Engine | Merchant and category classification |
| Transaction Validator | Verify amounts and transaction data |
| Room Database | Store wallet and expense records |
| Pocket Money Engine | Calculate wallet balance |
| Budget Engine | Maintain category budgets |
| Receipt Repository | Associate images with transactions |

### Privacy principles

- Wallet balances are private local financial data.
- Receipt images should remain on the device by default.
- OCR should run locally when possible.
- AI processing should follow the user's configured privacy and AI preferences.
- Only necessary extracted text should be sent to a cloud AI service when cloud processing is enabled.
- API credentials must never be embedded in the application.

Pocket Money should work without requiring users to connect their banking accounts.

---

# 13. Suggested User Experience

The entire process should require minimal interaction.

### First-time experience

1. Open SeaWeed.
2. Select Pocket Money.
3. Enter current wallet balance.
4. Confirm.
5. Start tracking.

### Everyday purchase

1. Open SeaWeed.
2. Tap Scan Receipt.
3. Photograph receipt.
4. OCR extracts purchase information.
5. AI identifies the category.
6. Confirm payment method and amount.
7. SeaWeed updates the wallet and budget.

The objective is to make recording a purchase almost effortless.

### Design philosophy

Pocket Money should not feel like accounting software.

It should feel like having a smart wallet.

The user should be able to open SeaWeed and immediately answer:

**How much cash do I have right now?**

---

# 14. Future Enhancements

Once the core feature is established, several additional capabilities become possible.

### Cash Flow Intelligence

SeaWeed could show how quickly the user spends physical cash.

For example:
- Average daily cash spending.
- Average weekly cash spending.
- Average cash withdrawal.
- Average time between cash replenishments.

### Cash Spending Predictions

Based on historical spending, SeaWeed could estimate how many days the remaining cash will last.

Example:

Current wallet: $86.40.

Average daily spending: $12.

Estimated remaining cash duration: 7.2 days.

This should be presented as an estimate, not a guarantee.

### Multiple Wallets

Support different cash locations:
- Main wallet.
- Travel wallet.
- Emergency cash.
- Household cash.

### Travel Mode

Pocket Money could support multiple currencies.

For example:
- $100 USD.
- €50 EUR.
- £20 GBP.

Each wallet or cash balance should retain its original currency, with optional conversion for reporting.

### Spending Insights

SeaWeed could identify:
- Where physical cash is being spent.
- Which categories consume the most cash.
- How much cash is spent on restaurants.
- How cash spending changes over time.

### Receipt Item Intelligence

Instead of categorizing the entire receipt into a single budget, SeaWeed could eventually divide purchases into separate categories using individual receipt items.

For example, a grocery receipt could contain:
- Food.
- Household cleaning supplies.
- Personal care products.

The system could distribute the expense across the appropriate budgets while deducting the total cash payment just once.

---

# 15. MVP Scope

The first release should focus on making the central experience reliable.

### Required MVP Features

1. Create Pocket Money wallet.
2. Set opening cash balance.
3. Add cash.
4. Photograph receipts.
5. OCR receipt extraction.
6. AI merchant and category classification.
7. Cash, card, and split payment selection.
8. Update the appropriate spending budget.
9. Automatically deduct cash expenses.
10. Display current wallet balance.
11. Manual expense entry.
12. Manual balance correction.
13. Transaction history.
14. Refund and transaction correction support.
15. Local database persistence.

### Not Required for MVP

- Multiple wallets.
- Currency exchange.
- Cash spending predictions.
- Advanced receipt item classification.
- Physical currency recognition.
- Bank account integration.

The priority is to make the basic experience work exceptionally well.

---

# 16. Success Criteria

Pocket Money will be successful when users can manage their physical cash without needing to manually maintain a financial record.

The most important measures are:

- Time required to record a purchase.
- OCR extraction accuracy.
- Merchant and category classification accuracy.
- Percentage of transactions correctly assigned to payment methods.
- Wallet balance accuracy after reconciliation.
- Number of receipts successfully processed.
- Frequency of Pocket Money usage.

The ultimate measure is whether users trust SeaWeed to tell them how much money they have in their wallet.

---

# 17. The Bigger Vision

Pocket Money represents something larger than a feature for recording cash expenses.

It gives SeaWeed the ability to track a financial resource that traditional digital banking applications often overlook: physical money.

A user's financial life is not exclusively represented by bank accounts and credit cards.

It also includes:
- Cash in their wallet.
- Cash at home.
- Cash used for everyday purchases.
- Cash received from other people.
- Cash spent while traveling.

SeaWeed can bring these financial activities into one coherent budgeting system.

The concept is deliberately simple:

**Add your cash. Photograph your receipts. SeaWeed keeps track of your money.**

## The SeaWeed Pocket Money Promise

**Know what you have. Know what you spend. Always know what's left.**