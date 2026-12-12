package com.zoewave.probase.seaweed.model.finance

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
