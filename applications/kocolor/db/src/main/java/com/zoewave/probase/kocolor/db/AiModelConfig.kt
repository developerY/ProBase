package com.zoewave.probase.kocolor.db

import android.util.Log
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/** AI model names. The defaults are used until Remote Config supplies something else. */
data class AiModels(
    val default: String = "gemini-flash-lite-latest",
    val fallback: String = "gemini-3.8-flash",
    val gemma: String = "gemma-4-26b-a4b-it",
    val retiredPrefixes: List<String> = listOf("gemini-1.", "gemini-2.")
) {
    /** Returns the user's saved model, or the default if there is none or it has been retired. */
    fun resolve(savedModel: String?): String =
        if (savedModel.isNullOrBlank() || retiredPrefixes.any { savedModel.startsWith(it) }) default else savedModel

    companion object {
        const val KEY_DEFAULT = "ai_default_model"
        const val KEY_FALLBACK = "ai_fallback_model"
        const val KEY_GEMMA = "ai_gemma_model"
        const val KEY_RETIRED_PREFIXES = "ai_retired_model_prefixes"

        private val GEMINI_NAME = Regex("gemini-[a-z0-9.-]+")
        private val GEMMA_NAME = Regex("gemma-[a-z0-9.-]+")
        private val PREFIX = Regex("(gemini|gemma)-[a-z0-9.-]+")

        /** [read] returns "" for unset keys. Unset or malformed values keep the built-in default. */
        fun from(read: (key: String) -> String): AiModels {
            val builtIn = AiModels()
            fun name(key: String, format: Regex, default: String) =
                read(key).trim().takeIf(format::matches) ?: default

            return AiModels(
                default = name(KEY_DEFAULT, GEMINI_NAME, builtIn.default),
                fallback = name(KEY_FALLBACK, GEMINI_NAME, builtIn.fallback),
                gemma = name(KEY_GEMMA, GEMMA_NAME, builtIn.gemma),
                retiredPrefixes = read(KEY_RETIRED_PREFIXES).split(",").map { it.trim() }
                    .filter(PREFIX::matches)
                    .ifEmpty { builtIn.retiredPrefixes }
            )
        }
    }
}

/** Loads [AiModels] from Firebase Remote Config, so models can be changed without an app update. */
@Singleton
class AiModelConfig @Inject constructor() {

    private val _models = MutableStateFlow(AiModels())
    val models: StateFlow<AiModels> = _models.asStateFlow()

    /** Applies the values saved on the device, then checks for newer ones (at most every 12 hours). */
    suspend fun refresh() {
        try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()
            remoteConfig.activate().await()
            _models.value = AiModels.from(remoteConfig::getString)

            remoteConfig.fetchAndActivate().await()
            _models.value = AiModels.from(remoteConfig::getString)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AiModelConfig", "Could not refresh AI models; keeping the current ones", e)
        }
    }
}
