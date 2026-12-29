package com.zoewave.probase.seaweed.features.cashflow.domain

import com.zoewave.probase.seaweed.data.TransactionRepository
import com.zoewave.probase.seaweed.data.UserSettingsRepository
import com.zoewave.probase.seaweed.features.cashflow.data.LocalCashFlowRepository
import com.zoewave.probase.seaweed.model.SpendingType
import com.zoewave.probase.seaweed.model.Transaction
import com.zoewave.probase.seaweed.model.UserSettings
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class CashFlowEngineTest {

    private val fixedClock = Clock.fixed(
        Instant.parse("2026-05-10T12:00:00Z"),
        ZoneId.of("UTC")
    )
    private val engine = CashFlowEngine(fixedClock)

    @Test
    fun `generateAwareness computes dynamic daysUntilOverrun instead of hardcoded constant`() {
        // Income $3,000 (300,000c), spent $1,500 (150,000c) by day 10 -> daily pace $150/day (15,000c)
        // Projected 30-day spend = $4,500 -> projectedEndBalance = -$1,500 (< 0)
        // Remaining net balance = $1,500 / $150 per day = 10 days until overrun
        val summary = engine.calculateSummary(
            incomeCents = 300_000L,
            expensesCents = 150_000L,
            monthDays = 30,
            currentDay = 10
        )
        val awareness = engine.generateAwareness(summary)
        assertTrue(awareness is CashFlowAwareness.Warning)
        assertEquals(10, (awareness as CashFlowAwareness.Warning).daysUntilOverrun)
    }

    @Test
    fun `generateAwareness returns Positive when savings rate exceeds 20 percent and projection is non-negative`() {
        val summary = engine.calculateSummary(
            incomeCents = 500_000L,
            expensesCents = 100_000L,
            monthDays = 30,
            currentDay = 15
        )
        val awareness = engine.generateAwareness(summary)
        assertTrue(awareness is CashFlowAwareness.Positive)
        val positive = awareness as CashFlowAwareness.Positive
        assertEquals(80, positive.savingsPercentage)
        assertEquals(400_000L, positive.savingsPotentialCents)
    }

    @Test
    fun `LocalCashFlowRepository computes 6-month historical trends from negative expenses`() = runTest {
        val txRepo = mockk<TransactionRepository>()
        val settingsRepo = mockk<UserSettingsRepository>()

        every { settingsRepo.getUserSettings() } returns flowOf(UserSettings(monthlyIncome = 4000.0))
        every { txRepo.getAllTransactions() } returns flowOf(
            listOf(
                Transaction(
                    id = "may_tx",
                    amountCents = -25_000L,
                    categoryId = "dining",
                    description = "May Dinner",
                    timestamp = Instant.parse("2026-05-05T12:00:00Z").toEpochMilli(),
                    defaultType = SpendingType.WANT
                ),
                Transaction(
                    id = "mar_tx",
                    amountCents = -60_000L,
                    categoryId = "housing",
                    description = "March Repair",
                    timestamp = Instant.parse("2026-03-15T12:00:00Z").toEpochMilli(),
                    defaultType = SpendingType.NEED
                )
            )
        )

        val repo = LocalCashFlowRepository(
            transactionRepository = txRepo,
            userSettingsRepository = settingsRepo,
            engine = engine,
            clock = fixedClock
        )

        val trend = repo.getHistoricalTrends().first()
        assertEquals(6, trend.summaries.size)
        // Last entry is May 2026
        assertEquals(5, trend.summaries.last().month.monthNumber)
        assertEquals(25_000L, trend.summaries.last().expensesCents)
        // March 2026 is index 3 (Dec, Jan, Feb, Mar, Apr, May)
        assertEquals(3, trend.summaries[3].month.monthNumber)
        assertEquals(60_000L, trend.summaries[3].expensesCents)
    }
}
