package com.zoewave.probase.kocolor.features.analyzer.data

import android.graphics.Bitmap
import com.zoewave.probase.core.model.ritual.*
import com.zoewave.probase.features.ai.core.AiInput
import com.zoewave.probase.features.ai.core.AiProvider
import com.zoewave.probase.kocolor.data.usecase.CapabilityRouter
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyzerEngine @Inject constructor(
    private val capabilityRouter: CapabilityRouter
) {

    private val json = Json { 
        ignoreUnknownKeys = true 
        coerceInputValues = true
    }

    private fun downscale(bitmap: Bitmap?): Bitmap? {
        if (bitmap == null) return null
        val maxEdge = 1024
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxEdge && height <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / maxOf(width, height)
        return Bitmap.createScaledBitmap(bitmap, (width * ratio).toInt(), (height * ratio).toInt(), true)
    }

    private suspend fun imageCapableProvider(): AiProvider? =
        capabilityRouter.getRankedAvailableProviders().firstOrNull { it.capability.supportsLocalImageIngestion }

    /** Product photos are only read on-device, so this is false on phones without on-device image AI. */
    suspend fun canAnalyzeProductPhotos(): Boolean = imageCapableProvider() != null

    /**
     * Returns null when no provider can read the photo. Never falls back to a text-only prompt:
     * without the image, the model would invent a product.
     */
    suspend fun analyzeCosmeticProduct(
        image: Bitmap
    ): CosmeticItem? {
        val downscaledImage = downscale(image) ?: return null
        val promptText = """
            Identify this cosmetic product from the image. 
            Extract product name, brand, shade name, and hex color.
            Categorize into: ${MicroCategory.entries.filter { it != MicroCategory.AI_PENDING }.joinToString(", ") { it.name }}
            
            Respond ONLY with valid JSON schema:
            {
              "name": "string",
              "brand": "string",
              "microCategory": "LIPSTICK",
              "shadeName": "string",
              "colorHex": "#HEX",
              "notes": "string"
            }
        """.trimIndent()

        return try {
            val provider = imageCapableProvider() ?: return null
            val response = provider.execute(AiInput.Multimodal(promptString = promptText, localImage = downscaledImage))
            val jsonText = response.getOrNull()?.text ?: return null
            val finalJson = com.zoewave.probase.features.ai.core.util.JsonSanitizer.extractFirstJsonObject(jsonText) ?: jsonText
            
            val result = json.decodeFromString<CosmeticItemJson>(finalJson)
            val micro = try { MicroCategory.valueOf(result.microCategory) } catch (e: Exception) { MicroCategory.OTHER }
            
            CosmeticItem(
                name = result.name,
                brand = result.brand,
                macroCategory = micro.macro,
                microCategory = micro,
                colorHex = result.colorHex ?: "#FFFFFF",
                shadeName = result.shadeName,
                notes = result.notes
            )
        } catch (e: Exception) {
            null
        }
    }
}

@kotlinx.serialization.Serializable
private data class CosmeticItemJson(
    val name: String,
    val brand: String,
    val microCategory: String,
    val shadeName: String? = null,
    val colorHex: String? = null,
    val notes: String? = null
)
