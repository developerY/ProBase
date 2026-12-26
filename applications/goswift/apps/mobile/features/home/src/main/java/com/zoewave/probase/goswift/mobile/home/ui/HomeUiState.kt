package com.zoewave.probase.goswift.mobile.home.ui

import com.zoewave.probase.goswift.data.caffeine.TelemetryPoint
import java.time.Instant

data class HomeUiState(
    val remainingMg: Double = 0.0,
    val timelineSeries: List<TelemetryPoint> = emptyList(),
    val evaluatedAt: Instant = Instant.EPOCH,
    val dailyConsumedMg: Double = 0.0,
    val limitMg: Double = 400.0,
    val halfLifeHours: Double = 5.0,
    val sleepThresholdMg: Double = 50.0,
    val microdoseQuantumMg: Double = 15.0,
    val sleepReadyLabel: String = "Below threshold now",
    val heartRateBpm: Long? = null,
    val hrvMs: Double? = null,
    val sleepDurationMinutes: Long? = null,
    val stepCount: Long? = null,
    val hydrationMl: Double = 0.0,
    val hydrationTargetMl: Int = 2400,
    val isHealthConnectAuthorized: Boolean = false,
    val disclaimerAccepted: Boolean = true,
    val isLoading: Boolean = false
)
