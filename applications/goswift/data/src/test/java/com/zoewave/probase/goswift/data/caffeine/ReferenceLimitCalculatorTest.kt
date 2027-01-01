package com.zoewave.probase.goswift.data.caffeine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReferenceLimitCalculatorTest {

    @Test
    fun `unset profile defaults to 400mg adult reference and null hydration`() {
        val result = ReferenceLimitCalculator.suggestReferenceLimits(UserCalculatorProfile())
        assertEquals(400.0, result.suggestedDailyLimitMg, 0.001)
        assertNull(result.suggestedHydrationTargetMl)
        assertTrue(result.basisLabel.contains("400 mg"))
    }

    @Test
    fun `age 16 to 17 without weight caps at 100mg teen reference`() {
        val result16 = ReferenceLimitCalculator.suggestReferenceLimits(UserCalculatorProfile(ageYears = 16))
        val result17 = ReferenceLimitCalculator.suggestReferenceLimits(UserCalculatorProfile(ageYears = 17))

        assertEquals(100.0, result16.suggestedDailyLimitMg, 0.001)
        assertEquals(100.0, result17.suggestedDailyLimitMg, 0.001)
        assertTrue(result16.basisLabel.contains("16–17"))
    }

    @Test
    fun `age 17 with low weight scales down below 100mg and clamps hydration floor to 1500mL`() {
        // 32 kg * 2.5 mg/kg = 80 mg; 32 kg * 30 mL/kg = 960 mL -> floored at 1500 mL
        val result = ReferenceLimitCalculator.suggestReferenceLimits(
            UserCalculatorProfile(ageYears = 17, weightKg = 32.0)
        )
        assertEquals(80.0, result.suggestedDailyLimitMg, 0.001)
        assertEquals(1500, result.suggestedHydrationTargetMl)
    }

    @Test
    fun `age 17 with higher weight never exceeds 100mg cap`() {
        // 60 kg * 2.5 mg/kg = 150 mg -> capped at 100 mg; hydration = 1800 mL
        val result = ReferenceLimitCalculator.suggestReferenceLimits(
            UserCalculatorProfile(ageYears = 17, weightKg = 60.0)
        )
        assertEquals(100.0, result.suggestedDailyLimitMg, 0.001)
        assertEquals(1800, result.suggestedHydrationTargetMl)
    }

    @Test
    fun `adult 18 plus scales by 5_7 mg per kg rounded to 5mg and caps at 400mg`() {
        // 50 kg * 5.7 = 285 mg; hydration = 1500 mL
        val lighterAdult = ReferenceLimitCalculator.suggestReferenceLimits(
            UserCalculatorProfile(ageYears = 25, weightKg = 50.0)
        )
        assertEquals(285.0, lighterAdult.suggestedDailyLimitMg, 0.001)
        assertEquals(1500, lighterAdult.suggestedHydrationTargetMl)

        // 80 kg * 5.7 = 456 mg -> capped at 400 mg; hydration = 2400 mL
        val heavierAdult = ReferenceLimitCalculator.suggestReferenceLimits(
            UserCalculatorProfile(ageYears = 30, weightKg = 80.0)
        )
        assertEquals(400.0, heavierAdult.suggestedDailyLimitMg, 0.001)
        assertEquals(2400, heavierAdult.suggestedHydrationTargetMl)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `profile rejects age below 16`() {
        UserCalculatorProfile(ageYears = 15)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `profile rejects out-of-range weight`() {
        UserCalculatorProfile(weightKg = 25.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `profile rejects NaN height`() {
        UserCalculatorProfile(heightCm = Double.NaN)
    }

    @Test
    fun `kg and lbs conversions round-trip accurately`() {
        val lbs = BodyMeasurementConverter.kgToLbs(70.0)
        assertEquals(154.32, lbs, 0.05)
        assertEquals(70.0, BodyMeasurementConverter.lbsToKg(lbs), 0.001)
        assertEquals("70", BodyMeasurementConverter.formatWeightDisplay(70.0, MeasurementUnitSystem.METRIC))
        assertEquals("154.3", BodyMeasurementConverter.formatWeightDisplay(70.0, MeasurementUnitSystem.IMPERIAL))
    }

    @Test
    fun `cm to feet and inches carries 12 inches cleanly into next foot`() {
        // 182.5 cm = 71.85 in -> rounds to 72 in -> 6 ft 0 in (not 5 ft 12 in)
        assertEquals(6 to 0, BodyMeasurementConverter.cmToFeetAndInches(182.5))
        assertEquals(5 to 9, BodyMeasurementConverter.cmToFeetAndInches(175.0))
        assertEquals(175.26, BodyMeasurementConverter.feetAndInchesToCm(5, 9), 0.01)
    }

    @Test
    fun `hydration formatting converts mL to fl oz in imperial mode`() {
        assertEquals("2100 mL", BodyMeasurementConverter.formatVolume(2100, MeasurementUnitSystem.METRIC))
        assertEquals("71 fl oz", BodyMeasurementConverter.formatVolume(2100, MeasurementUnitSystem.IMPERIAL))
        assertEquals("<1 fl oz", BodyMeasurementConverter.formatVolume(1, MeasurementUnitSystem.IMPERIAL))
        assertEquals("0 fl oz", BodyMeasurementConverter.formatVolume(0, MeasurementUnitSystem.IMPERIAL))
        // Every whole fl oz the Water tab accepts reads back as entered and stays within its 3000 mL cap
        (1..101).forEach { flOz ->
            val ml = BodyMeasurementConverter.flOzToMl(flOz)
            assertEquals(flOz, BodyMeasurementConverter.mlToFlOz(ml))
            assertTrue(ml <= 3000)
        }
    }
}
