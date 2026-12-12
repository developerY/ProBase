package com.zoewave.probase.seaweed.model.finance

import kotlin.math.abs

object PocketMoneyCalculator {

    fun calculateExpectedBalanceMinor(entries: List<WalletLedgerRecord>): Long {
        return entries.sumOf { it.signedAmountMinor }
    }

    fun calculateReconciliationDeltaMinor(expectedBalanceMinor: Long, physicallyCountedMinor: Long): Long {
        return physicallyCountedMinor - expectedBalanceMinor
    }

    fun calculatePeriodSummary(
        allEntries: List<WalletLedgerRecord>,
        periodStartEpochMs: Long,
        periodEndEpochMs: Long
    ): PocketMoneyPeriodSummary {
        val expectedBalanceMinor = calculateExpectedBalanceMinor(allEntries)
        val periodEntries = allEntries.filter { it.occurredAtEpochMs in periodStartEpochMs..periodEndEpochMs }

        val cashAddedInPeriodMinor = periodEntries
            .filter { it.entryType == WalletLedgerEntryType.CASH_ADDED_ATM || it.entryType == WalletLedgerEntryType.CASH_ADDED_OTHER }
            .sumOf { it.signedAmountMinor }

        var rawSpentMinor = periodEntries
            .filter { it.entryType == WalletLedgerEntryType.CASH_EXPENSE || it.entryType == WalletLedgerEntryType.CASH_TIP }
            .sumOf { abs(it.signedAmountMinor) }

        val refundsMinor = periodEntries
            .filter { it.entryType == WalletLedgerEntryType.CASH_REFUND }
            .sumOf { it.signedAmountMinor }

        rawSpentMinor -= refundsMinor
        if (rawSpentMinor < 0L) rawSpentMinor = 0L

        val purchaseCountInPeriod = periodEntries.count { it.entryType == WalletLedgerEntryType.CASH_EXPENSE }

        return PocketMoneyPeriodSummary(
            expectedBalanceMinor = expectedBalanceMinor,
            cashAddedInPeriodMinor = cashAddedInPeriodMinor,
            cashSpentInPeriodMinor = rawSpentMinor,
            purchaseCountInPeriod = purchaseCountInPeriod
        )
    }
}
