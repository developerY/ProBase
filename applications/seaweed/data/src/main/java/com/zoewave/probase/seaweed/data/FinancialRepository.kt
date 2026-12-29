package com.zoewave.probase.seaweed.data

import com.zoewave.probase.seaweed.model.CategoryOverview
import com.zoewave.probase.seaweed.model.FinancialProfile
import com.zoewave.probase.seaweed.model.finance.SeaweedMoney
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.absoluteValue

@Singleton
class FinancialRepository @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val recurringExpenseRepository: RecurringExpenseRepository,
    private val userSettingsRepository: UserSettingsRepository,
    private val budgetTargetRepository: BudgetTargetRepository,
    private val categoryRepository: CategoryRepository,
    private val clock: Clock
) {
    fun getFinancialProfile(): Flow<FinancialProfile> =
        combine(
            userSettingsRepository.getUserSettings(),
            recurringExpenseRepository.getTotalMonthlyImpactCents(),
            transactionRepository.getAllTransactions(),
            budgetTargetRepository.getTotalBudgetedAmountCents(),
            getCategoryOverviews()
        ) { settings, fixedCostsCents, transactions, budgetedCents, categories ->
            val incomeCents = SeaweedMoney.dollarsToCents(settings.monthlyIncome)
            val realStarting = incomeCents - fixedCostsCents
            val startOfMonth = currentMonthStartEpochMillis()

            val monthlyVariable = transactions
                .filter { it.timestamp >= startOfMonth && it.amountCents < 0L }
                .sumOf { it.amountCents.absoluteValue }

            FinancialProfile(
                monthlyIncomeCents = incomeCents,
                totalFixedCostsCents = fixedCostsCents,
                realStartingBalanceCents = realStarting,
                monthlyVariableSpendingCents = monthlyVariable,
                flexibleMoneyRemainingCents = realStarting - monthlyVariable,
                totalBudgetedAmountCents = budgetedCents,
                unallocatedMoneyCents = realStarting - budgetedCents,
                categoryOverviews = categories,
                monthProgress = getMonthProgress()
            )
        }

    fun getCategoryOverviews(): Flow<List<CategoryOverview>> =
        combine(
            transactionRepository.getAllTransactions(),
            budgetTargetRepository.getAllBudgets(),
            categoryRepository.getAllCategories()
        ) { transactions, budgets, categories ->
            val startOfMonth = currentMonthStartEpochMillis()
            val monthlyTransactions = transactions.filter { it.timestamp >= startOfMonth && it.amountCents < 0L }
            val budgetsMap = budgets.associateBy { it.categoryId }
            val categoriesMap = categories.associateBy { it.id }

            val allCategoryIds = (monthlyTransactions.map { it.categoryId } + budgets.map { it.categoryId }).distinct()

            allCategoryIds.map { categoryId ->
                val spent = monthlyTransactions
                    .filter { it.categoryId == categoryId }
                    .sumOf { it.amountCents.absoluteValue }
                val count = monthlyTransactions.count { it.categoryId == categoryId }
                val limit = budgetsMap[categoryId]?.limitAmountCents
                val name = categoriesMap[categoryId]?.name ?: categoryId

                CategoryOverview(
                    id = categoryId,
                    name = name,
                    totalAmountCents = spent,
                    transactionCount = count,
                    limitAmountCents = limit,
                    remainingAmountCents = limit?.let { it - spent },
                    progressPercentage = limit?.takeIf { it > 0L }?.let { (spent.toFloat() / it).coerceIn(0f, 2f) } ?: 0f
                )
            }.sortedByDescending { it.totalAmountCents }
        }

    fun getMonthProgress(): Float {
        val now = ZonedDateTime.now(clock)
        val daysInMonth = YearMonth.from(now).lengthOfMonth()
        return (now.dayOfMonth.toFloat() / daysInMonth).coerceIn(0f, 1f)
    }

    private fun currentMonthStartEpochMillis(): Long =
        ZonedDateTime.now(clock)
            .withDayOfMonth(1)
            .truncatedTo(ChronoUnit.DAYS)
            .toInstant()
            .toEpochMilli()
}
