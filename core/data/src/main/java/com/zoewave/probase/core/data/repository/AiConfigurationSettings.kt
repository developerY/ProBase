package com.zoewave.probase.core.data.repository

import kotlinx.coroutines.flow.Flow

/**
 * Common settings interface for AI configuration.
 * Apps must implement this to provide persistence for AI preferences.
 */
interface AiConfigurationSettings {
    val isAiEnabledFlow: Flow<Boolean>
    suspend fun saveAiEnabled(enabled: Boolean)

    val aiModelFlow: Flow<String>
    suspend fun saveAiModel(model: String)

    /** Gemini models to try, in order, when the selected one fails. Null uses the built-in fallbacks. */
    val fallbackAiModels: List<String>? get() = null

    /** Model for the Gemma cloud provider. Null uses the built-in one. */
    val gemmaModel: String? get() = null

    // Secure Storage delegation
    fun getGeminiApiKey(): String?
    val isGeminiApiKeySetFlow: Flow<Boolean>
    suspend fun saveGeminiApiKey(apiKey: String?)

    // BYOK Key
    val useByokKey: Flow<Boolean>
    suspend fun saveUseByokKey(enabled: Boolean)

    // Local On-Device AI
    val useLocalAi: Flow<Boolean>
    suspend fun saveUseLocalAi(enabled: Boolean)

    // Firebase Vertex AI
    val useFirebaseVertexAi: Flow<Boolean>
    suspend fun saveUseFirebaseVertexAi(enabled: Boolean)

    // Download AI
    val useDownloadAi: Flow<Boolean>
    suspend fun saveUseDownloadAi(enabled: Boolean)
}
