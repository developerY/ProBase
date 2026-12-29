package com.zoewave.probase.seaweed.data

import com.zoewave.probase.seaweed.model.BudgetTarget
import com.zoewave.probase.seaweed.model.Category
import com.zoewave.probase.seaweed.model.SpendingType
import com.zoewave.probase.seaweed.model.Transaction
import com.zoewave.probase.seaweed.model.UserSettings
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class FinancialRepositoryTest {

    // 2026-05-15T12:00:00Z (May has 31 days -> day 15/31)
    private val fixedClock: Clock = Clock.fixed(
        Instant.parse("2026-05-15T12:00:00Z"),
        ZoneId.of("UTC")
    )

    @Test
    fun `getFinancialProfile does not 100x fixed costs or budgets and aggregates negative expenses`() = runTest {
        val transactionRepo = mockk<TransactionRepository>()
        val recurringRepo = mockk<RecurringExpenseRepository>()
        val settingsRepo = mockk<UserSettingsRepository>()
        val budgetRepo = mockk<BudgetTargetRepository>()
        val categoryRepo = mockk<CategoryRepository>()

        val mayTxTimestamp = Instant.parse("2026-05-10T10:00:00Z").toEpochMilli()
        val aprilTxTimestamp = Instant.parse("2026-04-25T10:00:00Z").toEpochMilli()

        every { settingsRepo.getUserSettings() } returns flowOf(UserSettings(monthlyIncome = 5000.0))
        // $1,500.00 in cents
        every { recurringRepo.getTotalMonthlyImpactCents() } returns flowOf(150_000L)
        // $800.00 in cents
        every { budgetRepo.getTotalBudgetedAmountCents() } returns flowOf(80_000L)
        every { budgetRepo.getAllBudgets() } returns flowOf(
            listOf(BudgetTarget(categoryId = "dining", limitAmountCents = 80_000L))
        )
        every { categoryRepo.getAllCategories() } returns flowOf(
            listOf(Category("dining", "Dining", SpendingType.WANT, "🍽️"))
        )
        every { transactionRepo.getAllTransactions() } returns flowOf(
            listOf(
                // Current-month negative expense (-$125.50)
                Transaction("tx_may_1", -12_550L, "dining", "Dinner", mayTxTimestamp, defaultType = SpendingType.WANT),
                // Current-month positive refund/income (+$50.00) must NOT count as variable spending
                Transaction("tx_may_inc", 5_000L, "income", "Rebate", mayTxTimestamp, defaultType = SpendingType.NEED),
                // Previous-month expense (-$999.00) must NOT bleed into May
                Transaction("tx_apr_1", -99_900L, "dining", "April Spend", aprilTxTimestamp, defaultType = SpendingType.WANT)
            )
        )

        val repo = FinancialRepository(
            transactionRepository = transactionRepo,
            recurringExpenseRepository = recurringRepo,
            userSettingsRepository = settingsRepo,
            budgetTargetRepository = budgetRepo,
            categoryRepository = categoryRepo,
            clock = fixedClock
        )

        val profile = repo.getFinancialProfile().first()

        assertEquals(500_000L, profile.monthlyIncomeCents)
        assertEquals(150_000L, profile.totalFixedCostsCents)
        assertEquals(350_000L, profile.realStartingBalanceCents)
        assertEquals(12_550L, profile.monthlyVariableSpendingCents)
        assertEquals(337_450L, profile.flexibleMoneyRemainingCents)
        assertEquals(80_000L, profile.totalBudgetedAmountCents)
        assertEquals(270_000L, profile.unallocatedMoneyCents)
        assertEquals(15f / 31f, profile.monthProgress, 0.001f)

        val diningOverview = profile.categoryOverviews.single { it.id == "dining" }
        assertEquals("Dining", diningOverview.name)
        assertEquals(12_550L, diningOverview.totalAmountCents)
        assertEquals(67_450L, diningOverview.remainingAmountCents)
    }
}
