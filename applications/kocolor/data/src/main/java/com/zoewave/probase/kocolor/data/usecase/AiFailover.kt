package com.zoewave.probase.kocolor.data.usecase

import android.util.Log
import com.zoewave.probase.features.ai.core.AiInput
import com.zoewave.probase.features.ai.core.AiProvider
import com.zoewave.probase.features.ai.core.util.JsonSanitizer
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Tries each available provider in rank order until one returns JSON that [parse] accepts.
 * Provider errors and malformed responses both move on to the next provider.
 *
 * @throws IllegalStateException if no provider is available or all of them fail.
 */
suspend fun <T> CapabilityRouter.executeWithFailover(
    buildInput: (AiProvider) -> AiInput,
    parse: (json: String) -> T
): T {
    val providers = getRankedAvailableProviders()
    check(providers.isNotEmpty()) { "No AI providers available" }

    var lastError: Throwable? = null
    for (provider in providers) {
        try {
            val text = provider.execute(buildInput(provider)).getOrThrow().text
            return parse(JsonSanitizer.extractFirstJsonObject(text) ?: text)
        } catch (e: Exception) {
            // Stop if the caller was cancelled; a provider's own timeout still fails over.
            currentCoroutineContext().ensureActive()
            Log.w("AiFailover", "Provider ${provider.capability.id} failed, trying next", e)
            lastError = e
        }
    }
    throw IllegalStateException("All AI providers failed: ${lastError?.localizedMessage}", lastError)
}
