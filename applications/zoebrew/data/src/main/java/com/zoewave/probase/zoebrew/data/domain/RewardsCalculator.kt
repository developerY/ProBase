package com.zoewave.probase.zoebrew.data.domain

object RewardsCalculator {
    fun calculateEarnedPoints(totalCents: Long): Int = (totalCents / 20L).toInt()
}
