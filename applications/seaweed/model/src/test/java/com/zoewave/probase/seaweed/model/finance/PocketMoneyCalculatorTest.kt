package com.zoewave.probase.seaweed.model.finance

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class PocketMoneyCalculatorTest {

    private fun mockEntry(type: WalletLedgerEntryType, amount: Long, time: Long = 100L): WalletLedgerRecord {
        return WalletLedgerRecord(
            entryId = UUID.randomUUID().toString(),
            entryType = type,
            signedAmountMinor = amount,
            occurredAtEpochMs = time
        )
    }

    @Test
    fun `Empty ledger returns 0L expected balance`() {
        val balance = PocketMoneyCalculator.calculateExpectedBalanceMinor(emptyList())
        assertEquals(0L, balance)
    }

    @Test
    fun `Complex ledger reconciles correct balance`() {
        val ledger = listOf(
            mockEntry(WalletLedgerEntryType.OPENING_BALANCE, 10000L),
            mockEntry(WalletLedgerEntryType.CASH_ADDED_ATM, 10000L),
            mockEntry(WalletLedgerEntryType.CASH_EXPENSE, -1360L),
            mockEntry(WalletLedgerEntryType.CASH_EXPENSE, -2500L),
            mockEntry(WalletLedgerEntryType.CASH_EXPENSE, -450L),
            mockEntry(WalletLedgerEntryType.CASH_REMOVED, -2000L)
        )
        val expected = 10000L + 10000L - 1360L - 2500L - 450L - 2000L
        assertEquals(13690L, expected)
        assertEquals(expected, PocketMoneyCalculator.calculateExpectedBalanceMinor(ledger))
    }

    @Test
    fun `Opening balance excluded from cashAddedInPeriodMinor and purchaseCount`() {
        val ledger = listOf(
            mockEntry(WalletLedgerEntryType.OPENING_BALANCE, 5000L, 50L),
            mockEntry(WalletLedgerEntryType.CASH_ADDED_ATM, 2000L, 100L),
            mockEntry(WalletLedgerEntryType.CASH_EXPENSE, -1000L, 150L)
        )
        val summary = PocketMoneyCalculator.calculatePeriodSummary(ledger, 0L, 200L)

        assertEquals(6000L, summary.expectedBalanceMinor)
        assertEquals(2000L, summary.cashAddedInPeriodMinor) // 5000L opening balance is excluded
        assertEquals(1, summary.purchaseCountInPeriod)
    }

    @Test
    fun `Split payment calculates correct total outflow`() {
        val split = SplitPaymentAllocation(
            totalPurchaseMinor = 4000L,
            cashPortionMinor = 2000L,
            cardPortionMinor = 2000L
        )
        assertEquals(2000L, split.totalCashOutflowMinor)
    }

    @Test
    fun `Split payment with cash tip calculates correct total outflow`() {
        val split = SplitPaymentAllocation(
            totalPurchaseMinor = 4000L,
            cashPortionMinor = 2000L,
            cardPortionMinor = 2000L,
            cashTipMinor = 500L
        )
        assertEquals(2500L, split.totalCashOutflowMinor)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `Split payment with invalid totals throws exception`() {
        SplitPaymentAllocation(
            totalPurchaseMinor = 4000L,
            cashPortionMinor = 3000L, // 3000 + 2000 != 4000
            cardPortionMinor = 2000L
        )
    }

    @Test
    fun `Reconciliation delta calculates correctly when physically short`() {
        val delta = PocketMoneyCalculator.calculateReconciliationDeltaMinor(
            expectedBalanceMinor = 8640L,
            physicallyCountedMinor = 7640L
        )
        assertEquals(-1000L, delta)
    }

    @Test
    fun `Reconciliation delta is zero when perfectly matched`() {
        val delta = PocketMoneyCalculator.calculateReconciliationDeltaMinor(
            expectedBalanceMinor = 8640L,
            physicallyCountedMinor = 8640L
        )
        assertEquals(0L, delta)
    }

    @Test
    fun `Cash refund increases expected balance and reduces cash spent in period`() {
        val ledger = listOf(
            mockEntry(WalletLedgerEntryType.OPENING_BALANCE, 5000L, 50L),
            mockEntry(WalletLedgerEntryType.CASH_EXPENSE, -2000L, 100L),
            mockEntry(WalletLedgerEntryType.CASH_REFUND, 1000L, 150L)
        )
        val summary = PocketMoneyCalculator.calculatePeriodSummary(ledger, 0L, 200L)

        assertEquals(4000L, summary.expectedBalanceMinor)
        assertEquals(1000L, summary.cashSpentInPeriodMinor) // 2000 spent - 1000 refunded
    }

    @Test
    fun `Negative balance resolves correctly without exceptions`() {
        val ledger = listOf(
            mockEntry(WalletLedgerEntryType.OPENING_BALANCE, 2000L, 50L),
            mockEntry(WalletLedgerEntryType.CASH_EXPENSE, -4500L, 100L)
        )
        val balance = PocketMoneyCalculator.calculateExpectedBalanceMinor(ledger)
        assertEquals(-2500L, balance)
    }
}
