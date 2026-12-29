package com.zoewave.probase.seaweed.features.cashflow.data

import com.zoewave.probase.seaweed.data.TransactionRepository
import com.zoewave.probase.seaweed.data.UserSettingsRepository
import com.zoewave.probase.seaweed.features.cashflow.domain.CashFlowEngine
import com.zoewave.probase.seaweed.features.cashflow.domain.CashFlowRepository
import com.zoewave.probase.seaweed.features.cashflow.domain.CashFlowSummary
import com.zoewave.probase.seaweed.features.cashflow.domain.CashFlowTrend
import com.zoewave.probase.seaweed.model.finance.SeaweedMoney
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlin.math.abs

class LocalCashFlowRepository @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val userSettingsRepository: UserSettingsRepository,
    private val engine: CashFlowEngine,
    private val clock: Clock
) : CashFlowRepository {

    override fun getCurrentMonthSummary(): Flow<CashFlowSummary> {
        return combine(
            transactionRepository.getAllTransactions(),
            userSettingsRepository.getUserSettings()
        ) { transactions, settings ->
            val now = ZonedDateTime.now(clock)
            val currentYm = YearMonth.from(now)
            val zone = clock.zone
            val currentMonthTransactions = transactions.filter { tx ->
                val dt = Instant.ofEpochMilli(tx.timestamp).atZone(zone)
                YearMonth.from(dt) == currentYm
            }

            val incomeCents = SeaweedMoney.dollarsToCents(settings.monthlyIncome)
            val expenseCents = currentMonthTransactions
                .filter { it.amountCents < 0L }
                .sumOf { abs(it.amountCents) }

            engine.calculateSummary(
                incomeCents = incomeCents,
                expensesCents = expenseCents,
                monthDays = currentYm.lengthOfMonth(),
                currentDay = now.dayOfMonth,
                referenceDate = LocalDate(now.year, now.monthValue, now.dayOfMonth)
            )
        }
    }

    override fun getHistoricalTrends(): Flow<CashFlowTrend> {
        return combine(
            transactionRepository.getAllTransactions(),
            userSettingsRepository.getUserSettings()
        ) { transactions, settings ->
            val now = ZonedDateTime.now(clock)
            val currentYm = YearMonth.from(now)
            val zone = clock.zone
            val incomeCents = SeaweedMoney.dollarsToCents(settings.monthlyIncome)
            val grouped = transactions.groupBy { tx ->
                YearMonth.from(Instant.ofEpochMilli(tx.timestamp).atZone(zone))
            }

            val summaries = (5 downTo 0).map { offset ->
                val ym = currentYm.minusMonths(offset.toLong())
                val monthTxs = grouped[ym].orEmpty()
                val expenseCents = monthTxs
                    .filter { it.amountCents < 0L }
                    .sumOf { abs(it.amountCents) }
                val days = ym.lengthOfMonth()
                val activeDay = if (ym == currentYm) now.dayOfMonth else days
                engine.calculateSummary(
                    incomeCents = incomeCents,
                    expensesCents = expenseCents,
                    monthDays = days,
                    currentDay = activeDay,
                    referenceDate = LocalDate(ym.year, ym.monthValue, activeDay)
                )
            }
            CashFlowTrend(summaries)
        }
    }
}
