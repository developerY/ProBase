package com.zoewave.probase.kocolor.db

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zoewave.probase.core.data.repository.AiConfigurationSettings
import com.zoewave.probase.core.data.repository.HydrationSettings
import com.zoewave.probase.core.data.repository.SecureApiKeyRepository
import com.zoewave.probase.features.ai.capture.domain.SmartCaptureSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kocolor_settings")

@Singleton
class KoColorSettings @Inject constructor(
    @ApplicationContext private val context: Context,
    private val secureApiKeyRepository: SecureApiKeyRepository,
    private val aiModelConfig: AiModelConfig
) : AiConfigurationSettings, SmartCaptureSettings, HydrationSettings {

    private object PreferencesKeys {
        val IS_AI_ENABLED = booleanPreferencesKey("is_ai_enabled")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val APP_THEME = stringPreferencesKey("app_theme")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val HYDRATION_GOAL = androidx.datastore.preferences.core.doublePreferencesKey("hydration_goal")
        val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        val USE_BYOK_KEY = booleanPreferencesKey("use_byok_key")
        val USE_LOCAL_AI = booleanPreferencesKey("use_local_ai")
        val USE_FIREBASE_VERTEX_AI = booleanPreferencesKey("use_firebase_vertex_ai")
        val USE_DOWNLOAD_AI = booleanPreferencesKey("use_download_ai")
    }

    val appThemeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.APP_THEME] ?: "LIGHT"
    }

    suspend fun saveAppTheme(theme: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.APP_THEME] = theme
        }
    }

    val colorPaletteFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.COLOR_PALETTE] ?: "CLASSIC"
    }

    suspend fun saveColorPalette(palette: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.COLOR_PALETTE] = palette
        }
    }

    override val hydrationGoalFlow: Flow<Double> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.HYDRATION_GOAL] ?: 2.7 // Updated default as requested
    }

    override suspend fun saveHydrationGoal(goal: Double) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HYDRATION_GOAL] = goal
        }
    }

    val temperatureUnitFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.TEMPERATURE_UNIT] ?: "CELSIUS"
    }

    suspend fun saveTemperatureUnit(unit: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.TEMPERATURE_UNIT] = unit
        }
    }

    // AiConfigurationSettings & SmartCaptureSettings
    override val isAiEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.IS_AI_ENABLED] ?: true
    }

    override suspend fun saveAiEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_AI_ENABLED] = enabled
        }
    }

    override val aiModelFlow: Flow<String> =
        combine(context.dataStore.data, aiModelConfig.models) { preferences, models ->
            models.resolve(preferences[PreferencesKeys.AI_MODEL])
        }

    override val fallbackAiModels: List<String>
        get() = aiModelConfig.models.value.let { listOf(it.default, it.fallback) }

    override val gemmaModel: String
        get() = aiModelConfig.models.value.gemma

    override val userAiModelFlow: Flow<String> = aiModelFlow

    override suspend fun saveAiModel(model: String) {
        val sanitizedModel = aiModelConfig.models.value.resolve(model)
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_MODEL] = sanitizedModel
        }
    }

    override fun getGeminiApiKey(): String? {
        return secureApiKeyRepository.getKey()
    }

    override val isGeminiApiKeySetFlow: Flow<Boolean> = secureApiKeyRepository.isKeySetFlow
    override val userApiKeyFlow: Flow<String?> = isGeminiApiKeySetFlow.map { if (it) getGeminiApiKey() else null }

    override suspend fun saveGeminiApiKey(apiKey: String?) {
        if (apiKey == null) {
            secureApiKeyRepository.deleteKey()
        } else {
            secureApiKeyRepository.saveKey(apiKey)
        }
    }

    override val useByokKey: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USE_BYOK_KEY] ?: true
    }

    override suspend fun saveUseByokKey(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.USE_BYOK_KEY] = enabled
        }
    }

    override val useLocalAi: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USE_LOCAL_AI] ?: true // Default to true for local execution
    }

    override suspend fun saveUseLocalAi(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.USE_LOCAL_AI] = enabled
        }
    }

    override val useFirebaseVertexAi: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USE_FIREBASE_VERTEX_AI] ?: true // Default to true for security
    }

    override suspend fun saveUseFirebaseVertexAi(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.USE_FIREBASE_VERTEX_AI] = enabled
        }
    }

    override val useDownloadAi: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USE_DOWNLOAD_AI] ?: false
    }

    override suspend fun saveUseDownloadAi(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.USE_DOWNLOAD_AI] = enabled
        }
    }
}
