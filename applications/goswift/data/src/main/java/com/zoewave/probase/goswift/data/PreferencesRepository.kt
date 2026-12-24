package com.zoewave.probase.goswift.data

import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import com.zoewave.probase.goswift.data.caffeine.UserCalculatorProfile
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val themeMode: Flow<String>
    val dailyLimitMg: Flow<Double>
    val halfLifeHours: Flow<Double>
    val sleepThresholdMg: Flow<Double>
    val microdoseQuantumMg: Flow<Double>
    val hydrationTargetMl: Flow<Int>
    val unitSystem: Flow<MeasurementUnitSystem>
    val calculatorProfile: Flow<UserCalculatorProfile>
    val curfewEnabled: Flow<Boolean>
    val aiAdvisoryEnabled: Flow<Boolean>
    val cloudAiConsentGranted: Flow<Boolean>
    val hapticsEnabled: Flow<Boolean>
    val disclaimerAccepted: Flow<Boolean>

    suspend fun setThemeMode(mode: String)
    suspend fun setDailyLimitMg(limit: Double)
    suspend fun setHalfLifeHours(hours: Double)
    suspend fun setSleepThresholdMg(threshold: Double)
    suspend fun setMicrodoseQuantumMg(mg: Double)
    suspend fun setHydrationTargetMl(targetMl: Int)
    suspend fun setUnitSystem(system: MeasurementUnitSystem)
    suspend fun setAgeYears(ageYears: Int?)
    suspend fun setWeightKg(weightKg: Double?)
    suspend fun setHeightCm(heightCm: Double?)
    suspend fun setCurfewEnabled(enabled: Boolean)
    suspend fun setAiAdvisoryEnabled(enabled: Boolean)
    suspend fun setCloudAiConsentGranted(granted: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setDisclaimerAccepted(accepted: Boolean)
}
