package com.zoewave.probase.seaweed.features.cashflow.domain

import kotlinx.datetime.LocalDate
import java.time.Clock
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlin.math.roundToInt

class CashFlowEngine @Inject constructor(
    private val clock: Clock
) {

    fun calculateSummary(
        incomeCents: Long,
        expensesCents: Long,
        monthDays: Int,
        currentDay: Int,
        referenceDate: LocalDate? = null
    ): CashFlowSummary {
        val net = incomeCents - expensesCents
        val rate = if (incomeCents > 0L) net.toFloat() / incomeCents else 0f
        val pace = if (currentDay > 0) expensesCents / currentDay else 0L
        val projection = incomeCents - (pace * monthDays)

        val date = referenceDate ?: run {
            val now = ZonedDateTime.now(clock)
            LocalDate(now.year, now.monthValue, now.dayOfMonth)
        }

        return CashFlowSummary(
            month = date,
            incomeCents = incomeCents,
            expensesCents = expensesCents,
            netBalanceCents = net,
            savingsRate = rate,
            dailyPaceCents = pace,
            projectedEndBalanceCents = projection
        )
    }

    fun generateAwareness(summary: CashFlowSummary): CashFlowAwareness {
        return when {
            summary.incomeCents > 0L && summary.savingsRate > 0.2f && summary.projectedEndBalanceCents >= 0L -> {
                val pct = (summary.savingsRate * 100f).roundToInt()
                CashFlowAwareness.Positive(
                    savingsPercentage = pct,
                    savingsPotentialCents = summary.netBalanceCents
                )
            }
            summary.projectedEndBalanceCents < 0L -> {
                val daysRemaining = when {
                    summary.netBalanceCents <= 0L -> 0
                    summary.dailyPaceCents > 0L -> (summary.netBalanceCents / summary.dailyPaceCents).toInt().coerceAtLeast(0)
                    else -> 0
                }
                CashFlowAwareness.Warning(daysUntilOverrun = daysRemaining)
            }
            else -> CashFlowAwareness.Neutral
        }
    }
}
