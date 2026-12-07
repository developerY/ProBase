package com.seacatz.brain

import com.seacatz.core.domain.model.ActivityType

/**
 * Versioned, deterministic, data-driven activity rule profile.
 * All speeds are canonical m/s, heights in m, periods in seconds.
 */
data class ActivityRuleProfile(
    val ruleSetId: String,
    val version: String,
    val activity: ActivityType,
    val author: String,
    val effectiveDate: String,
    val preferredWindRangeMs: ClosedFloatingPointRange<Double>,
    val acceptableWindRangeMs: ClosedFloatingPointRange<Double>,
    val maxGustSpreadMs: Double,
    val maxPreferredWaveHeightM: Double,
    val minPreferredWaveHeightM: Double = 0.0,
    val minPreferredWavePeriodS: Double = 0.0,
    val maxAcceptableWaveHeightM: Double,
    val maxPreferredCurrentMs: Double,
    val prefersLowWind: Boolean = false,
    val requiresWaveData: Boolean = false,
)

class ActivityRuleBook private constructor(
    private val profiles: Map<ActivityType, ActivityRuleProfile>,
) {
    fun profileFor(activity: ActivityType): ActivityRuleProfile? = profiles[activity]

    fun configuredActivities(): Set<ActivityType> = profiles.keys

    companion object {
        /**
         * Returns an intentionally empty rule book so every sport evaluates as RULES_NOT_CONFIGURED.
         */
        fun empty(): ActivityRuleBook = ActivityRuleBook(emptyMap())

        /**
         * Pilot rule book aligned with the Tarifa / Strait of Gibraltar reference baseline.
         * Parawing is intentionally left unconfigured to demonstrate explicit RULES_NOT_CONFIGURED handling.
         */
        fun tarifaPilot(): ActivityRuleBook = ActivityRuleBook(
            mapOf(
                ActivityType.WING_FOILING to ActivityRuleProfile(
                    ruleSetId = "WingFoiling-Tarifa",
                    version = "v1.2",
                    activity = ActivityType.WING_FOILING,
                    author = "SeaCatz Coastal Panel",
                    effectiveDate = "2026-12-01",
                    preferredWindRangeMs = 7.2..12.5,   // ~14–24 kt
                    acceptableWindRangeMs = 5.5..15.5,  // ~11–30 kt
                    maxGustSpreadMs = 4.5,              // ~8.7 kt spread
                    maxPreferredWaveHeightM = 1.6,
                    maxAcceptableWaveHeightM = 2.5,
                    maxPreferredCurrentMs = 0.55,       // ~1.07 kt watch drift
                ),
                ActivityType.SURFING to ActivityRuleProfile(
                    ruleSetId = "Surfing-Tarifa",
                    version = "v1.1",
                    activity = ActivityType.SURFING,
                    author = "SeaCatz Coastal Panel",
                    effectiveDate = "2026-12-01",
                    preferredWindRangeMs = 0.0..6.2,    // <= 12 kt clean
                    acceptableWindRangeMs = 0.0..10.5,  // <= 20 kt choppy/mixed
                    maxGustSpreadMs = 4.0,
                    minPreferredWaveHeightM = 0.8,
                    minPreferredWavePeriodS = 9.0,
                    maxPreferredWaveHeightM = 2.6,
                    maxAcceptableWaveHeightM = 3.8,
                    maxPreferredCurrentMs = 0.8,
                    prefersLowWind = true,
                    requiresWaveData = true,
                ),
                ActivityType.KITESURFING to ActivityRuleProfile(
                    ruleSetId = "Kitesurfing-Tarifa",
                    version = "v1.2",
                    activity = ActivityType.KITESURFING,
                    author = "SeaCatz Coastal Panel",
                    effectiveDate = "2026-12-01",
                    preferredWindRangeMs = 7.2..14.0,   // ~14–27 kt
                    acceptableWindRangeMs = 5.8..16.5,  // ~11–32 kt
                    maxGustSpreadMs = 4.5,
                    maxPreferredWaveHeightM = 1.8,
                    maxAcceptableWaveHeightM = 2.8,
                    maxPreferredCurrentMs = 0.8,
                ),
                ActivityType.WINDSURFING to ActivityRuleProfile(
                    ruleSetId = "Windsurfing-Tarifa",
                    version = "v1.1",
                    activity = ActivityType.WINDSURFING,
                    author = "SeaCatz Coastal Panel",
                    effectiveDate = "2026-12-01",
                    preferredWindRangeMs = 7.7..15.0,   // ~15–29 kt
                    acceptableWindRangeMs = 6.0..18.0,  // ~12–35 kt
                    maxGustSpreadMs = 5.0,
                    maxPreferredWaveHeightM = 2.2,
                    maxAcceptableWaveHeightM = 3.2,
                    maxPreferredCurrentMs = 0.6,
                ),
                ActivityType.PADDLEBOARDING_SUP to ActivityRuleProfile(
                    ruleSetId = "SUP-Tarifa",
                    version = "v1.1",
                    activity = ActivityType.PADDLEBOARDING_SUP,
                    author = "SeaCatz Coastal Panel",
                    effectiveDate = "2026-12-01",
                    preferredWindRangeMs = 0.0..4.5,    // <= ~9 kt
                    acceptableWindRangeMs = 0.0..6.7,   // <= ~13 kt
                    maxGustSpreadMs = 2.5,
                    maxPreferredWaveHeightM = 0.5,
                    maxAcceptableWaveHeightM = 0.9,
                    maxPreferredCurrentMs = 0.45,
                    prefersLowWind = true,
                ),
                ActivityType.SAILING to ActivityRuleProfile(
                    ruleSetId = "Sailing-Strait",
                    version = "v1.0",
                    activity = ActivityType.SAILING,
                    author = "SeaCatz Coastal Panel",
                    effectiveDate = "2026-12-01",
                    preferredWindRangeMs = 4.5..12.8,   // ~9–25 kt
                    acceptableWindRangeMs = 2.5..16.0,  // ~5–31 kt
                    maxGustSpreadMs = 5.5,
                    maxPreferredWaveHeightM = 2.0,
                    maxAcceptableWaveHeightM = 3.0,
                    maxPreferredCurrentMs = 1.0,
                ),
            ),
        )
    }
}
