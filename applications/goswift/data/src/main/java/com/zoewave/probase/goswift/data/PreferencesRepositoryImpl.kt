package com.zoewave.probase.goswift.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "goswift_preferences")

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : PreferencesRepository {

    private val THEME_MODE = stringPreferencesKey("theme_mode")
    private val DAILY_LIMIT_MG = doublePreferencesKey("daily_limit_mg")
    private val HALF_LIFE_HOURS = doublePreferencesKey("half_life_hours")
    private val SLEEP_THRESHOLD_MG = doublePreferencesKey("sleep_threshold_mg")
    private val MICRODOSE_QUANTUM_MG = doublePreferencesKey("microdose_quantum_mg")
    private val CURFEW_ENABLED = booleanPreferencesKey("curfew_enabled")
    private val AI_ADVISORY_ENABLED = booleanPreferencesKey("ai_advisory_enabled")
    private val CLOUD_AI_CONSENT = booleanPreferencesKey("cloud_ai_consent")
    private val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    private val DISCLAIMER_ACCEPTED = booleanPreferencesKey("disclaimer_accepted")

    override val themeMode: Flow<String> = context.dataStore.data.map { it[THEME_MODE] ?: "System" }
    override val dailyLimitMg: Flow<Double> = context.dataStore.data.map { it[DAILY_LIMIT_MG] ?: 400.0 }
    override val halfLifeHours: Flow<Double> = context.dataStore.data.map { it[HALF_LIFE_HOURS] ?: 5.0 }
    override val sleepThresholdMg: Flow<Double> = context.dataStore.data.map { it[SLEEP_THRESHOLD_MG] ?: 50.0 }
    override val microdoseQuantumMg: Flow<Double> = context.dataStore.data.map { it[MICRODOSE_QUANTUM_MG] ?: 15.0 }
    override val curfewEnabled: Flow<Boolean> = context.dataStore.data.map { it[CURFEW_ENABLED] ?: false }
    override val aiAdvisoryEnabled: Flow<Boolean> = context.dataStore.data.map { it[AI_ADVISORY_ENABLED] ?: false }
    override val cloudAiConsentGranted: Flow<Boolean> = context.dataStore.data.map { it[CLOUD_AI_CONSENT] ?: false }
    override val hapticsEnabled: Flow<Boolean> = context.dataStore.data.map { it[HAPTICS_ENABLED] ?: true }
    override val disclaimerAccepted: Flow<Boolean> = context.dataStore.data.map { it[DISCLAIMER_ACCEPTED] ?: false }

    override suspend fun setThemeMode(mode: String) { context.dataStore.edit { it[THEME_MODE] = mode } }
    override suspend fun setDailyLimitMg(limit: Double) { context.dataStore.edit { it[DAILY_LIMIT_MG] = limit } }
    override suspend fun setHalfLifeHours(hours: Double) { context.dataStore.edit { it[HALF_LIFE_HOURS] = hours } }
    override suspend fun setSleepThresholdMg(threshold: Double) { context.dataStore.edit { it[SLEEP_THRESHOLD_MG] = threshold } }
    override suspend fun setMicrodoseQuantumMg(mg: Double) { context.dataStore.edit { it[MICRODOSE_QUANTUM_MG] = mg } }
    override suspend fun setCurfewEnabled(enabled: Boolean) { context.dataStore.edit { it[CURFEW_ENABLED] = enabled } }
    override suspend fun setAiAdvisoryEnabled(enabled: Boolean) { context.dataStore.edit { it[AI_ADVISORY_ENABLED] = enabled } }
    override suspend fun setCloudAiConsentGranted(granted: Boolean) { context.dataStore.edit { it[CLOUD_AI_CONSENT] = granted } }
    override suspend fun setHapticsEnabled(enabled: Boolean) { context.dataStore.edit { it[HAPTICS_ENABLED] = enabled } }
    override suspend fun setDisclaimerAccepted(accepted: Boolean) { context.dataStore.edit { it[DISCLAIMER_ACCEPTED] = accepted } }
}
