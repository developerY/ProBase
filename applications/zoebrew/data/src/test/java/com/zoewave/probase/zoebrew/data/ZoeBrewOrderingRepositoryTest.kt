package com.zoewave.probase.zoebrew.data

import com.zoewave.probase.zoebrew.data.domain.RewardsCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoeBrewOrderingRepositoryTest {
    @Test
    fun `test points earn math`() {
        val earned = RewardsCalculator.calculateEarnedPoints(1020L)
        assertEquals(51, earned)
    }
}
