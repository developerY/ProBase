package com.zoewave.probase.goswift.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zoewave.probase.goswift.data.caffeine.BodyMeasurementConverter
import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import com.zoewave.probase.goswift.data.caffeine.UserCalculatorProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "goswift_preferences")

@Singleton
class PreferencesRepositoryImpl internal constructor(
    private val dataStore: DataStore<Preferences>
) : PreferencesRepository {

    @Inject
    constructor(@ApplicationContext context: Context) : this(context.dataStore)

    private val THEME_MODE = stringPreferencesKey("theme_mode")
    private val DAILY_LIMIT_MG = doublePreferencesKey("daily_limit_mg")
    private val HALF_LIFE_HOURS = doublePreferencesKey("half_life_hours")
    private val SLEEP_THRESHOLD_MG = doublePreferencesKey("sleep_threshold_mg")
    private val MICRODOSE_QUANTUM_MG = doublePreferencesKey("microdose_quantum_mg")
    private val HYDRATION_TARGET_ML = intPreferencesKey("hydration_target_ml")
    private val UNIT_SYSTEM = stringPreferencesKey("unit_system")
    private val PROFILE_AGE_YEARS = intPreferencesKey("profile_age_years")
    private val PROFILE_WEIGHT_KG = doublePreferencesKey("profile_weight_kg")
    private val PROFILE_HEIGHT_CM = doublePreferencesKey("profile_height_cm")
    private val CURFEW_ENABLED = booleanPreferencesKey("curfew_enabled")
    private val AI_ADVISORY_ENABLED = booleanPreferencesKey("ai_advisory_enabled")
    private val CLOUD_AI_CONSENT = booleanPreferencesKey("cloud_ai_consent")
    private val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    private val DISCLAIMER_ACCEPTED = booleanPreferencesKey("disclaimer_accepted")

    override val themeMode: Flow<String> = dataStore.data.map { it[THEME_MODE] ?: ThemeMode.SYSTEM.name }
    override val dailyLimitMg: Flow<Double> = dataStore.data.map { (it[DAILY_LIMIT_MG] ?: 400.0).coerceIn(50.0, 1000.0) }
    override val halfLifeHours: Flow<Double> = dataStore.data.map { (it[HALF_LIFE_HOURS] ?: 5.0).coerceIn(1.0, 15.0) }
    override val sleepThresholdMg: Flow<Double> = dataStore.data.map { (it[SLEEP_THRESHOLD_MG] ?: 50.0).coerceIn(10.0, 200.0) }
    override val microdoseQuantumMg: Flow<Double> = dataStore.data.map { (it[MICRODOSE_QUANTUM_MG] ?: 15.0).coerceIn(5.0, 100.0) }
    override val hydrationTargetMl: Flow<Int> = dataStore.data.map { (it[HYDRATION_TARGET_ML] ?: 2400).coerceIn(1000, 6000) }
    override val unitSystem: Flow<MeasurementUnitSystem> = dataStore.data.map { prefs ->
        val raw = prefs[UNIT_SYSTEM]
        MeasurementUnitSystem.entries.find { it.name.equals(raw, ignoreCase = true) }
            ?: MeasurementUnitSystem.METRIC
    }
    override val calculatorProfile: Flow<UserCalculatorProfile> = dataStore.data.map { prefs ->
        val age = prefs[PROFILE_AGE_YEARS]?.takeIf {
            it in BodyMeasurementConverter.MIN_AGE_YEARS..BodyMeasurementConverter.MAX_AGE_YEARS
        }
        val weight = prefs[PROFILE_WEIGHT_KG]?.takeIf {
            it.isFinite() && it in BodyMeasurementConverter.MIN_WEIGHT_KG..BodyMeasurementConverter.MAX_WEIGHT_KG
        }
        val height = prefs[PROFILE_HEIGHT_CM]?.takeIf {
            it.isFinite() && it in BodyMeasurementConverter.MIN_HEIGHT_CM..BodyMeasurementConverter.MAX_HEIGHT_CM
        }
        UserCalculatorProfile(ageYears = age, weightKg = weight, heightCm = height)
    }
    override val curfewEnabled: Flow<Boolean> = dataStore.data.map { it[CURFEW_ENABLED] ?: false }
    override val aiAdvisoryEnabled: Flow<Boolean> = dataStore.data.map { it[AI_ADVISORY_ENABLED] ?: true }
    override val cloudAiConsentGranted: Flow<Boolean> = dataStore.data.map { it[CLOUD_AI_CONSENT] ?: false }
    override val hapticsEnabled: Flow<Boolean> = dataStore.data.map { it[HAPTICS_ENABLED] ?: true }
    override val disclaimerAccepted: Flow<Boolean> = dataStore.data.map { it[DISCLAIMER_ACCEPTED] ?: false }

    override suspend fun setThemeMode(mode: String) { dataStore.edit { it[THEME_MODE] = mode } }
    override suspend fun setDailyLimitMg(limit: Double) { dataStore.edit { it[DAILY_LIMIT_MG] = limit.coerceIn(50.0, 1000.0) } }
    override suspend fun setHalfLifeHours(hours: Double) { dataStore.edit { it[HALF_LIFE_HOURS] = hours.coerceIn(1.0, 15.0) } }
    override suspend fun setSleepThresholdMg(threshold: Double) { dataStore.edit { it[SLEEP_THRESHOLD_MG] = threshold.coerceIn(10.0, 200.0) } }
    override suspend fun setMicrodoseQuantumMg(mg: Double) { dataStore.edit { it[MICRODOSE_QUANTUM_MG] = mg.coerceIn(5.0, 100.0) } }
    override suspend fun setHydrationTargetMl(targetMl: Int) { dataStore.edit { it[HYDRATION_TARGET_ML] = targetMl.coerceIn(1000, 6000) } }
    override suspend fun setUnitSystem(system: MeasurementUnitSystem) { dataStore.edit { it[UNIT_SYSTEM] = system.name } }
    override suspend fun setAgeYears(ageYears: Int?) {
        dataStore.edit { prefs ->
            if (ageYears == null) prefs.remove(PROFILE_AGE_YEARS)
            else prefs[PROFILE_AGE_YEARS] = ageYears.coerceIn(BodyMeasurementConverter.MIN_AGE_YEARS, BodyMeasurementConverter.MAX_AGE_YEARS)
        }
    }
    override suspend fun setWeightKg(weightKg: Double?) {
        dataStore.edit { prefs ->
            if (weightKg == null || !weightKg.isFinite()) prefs.remove(PROFILE_WEIGHT_KG)
            else prefs[PROFILE_WEIGHT_KG] = weightKg.coerceIn(BodyMeasurementConverter.MIN_WEIGHT_KG, BodyMeasurementConverter.MAX_WEIGHT_KG)
        }
    }
    override suspend fun setHeightCm(heightCm: Double?) {
        dataStore.edit { prefs ->
            if (heightCm == null || !heightCm.isFinite()) prefs.remove(PROFILE_HEIGHT_CM)
            else prefs[PROFILE_HEIGHT_CM] = heightCm.coerceIn(BodyMeasurementConverter.MIN_HEIGHT_CM, BodyMeasurementConverter.MAX_HEIGHT_CM)
        }
    }
    override suspend fun setCurfewEnabled(enabled: Boolean) { dataStore.edit { it[CURFEW_ENABLED] = enabled } }
    override suspend fun setAiAdvisoryEnabled(enabled: Boolean) { dataStore.edit { it[AI_ADVISORY_ENABLED] = enabled } }
    override suspend fun setCloudAiConsentGranted(granted: Boolean) { dataStore.edit { it[CLOUD_AI_CONSENT] = granted } }
    override suspend fun setHapticsEnabled(enabled: Boolean) { dataStore.edit { it[HAPTICS_ENABLED] = enabled } }
    override suspend fun setDisclaimerAccepted(accepted: Boolean) { dataStore.edit { it[DISCLAIMER_ACCEPTED] = accepted } }
}
