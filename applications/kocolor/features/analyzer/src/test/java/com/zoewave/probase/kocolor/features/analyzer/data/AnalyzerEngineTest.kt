package com.zoewave.probase.kocolor.features.analyzer.data

import com.zoewave.probase.features.ai.core.AiInput
import io.mockk.unmockkStatic
import io.mockk.mockkStatic
import io.mockk.slot
import android.util.Log
import android.graphics.Bitmap
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.features.ai.core.AiProvider
import com.zoewave.probase.kocolor.data.usecase.CapabilityRouter
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class AnalyzerEngineTest {

    @Test
    fun productPhotoScan_neverAsksTextOnlyProviderToIdentifyAPhoto() = runTest {
        val cloud: AiProvider = mockk { every { capability.supportsLocalImageIngestion } returns false }
        val router: CapabilityRouter = mockk { coEvery { getRankedAvailableProviders() } returns listOf(cloud) }
        val photo: Bitmap = mockk { every { width } returns 100; every { height } returns 100 }
        val engine = AnalyzerEngine(router, mockk())

        assertThat(engine.canAnalyzeProductPhotos()).isFalse()
        assertThat(engine.analyzeCosmeticProduct(photo)).isNull()
        coVerify(exactly = 0) { cloud.execute(any()) }
    }

    @Test
    fun analyzeStyle_throwsInsteadOfReturningErrorTextAsAdvice() = runTest {
        val router: CapabilityRouter = mockk { coEvery { getRankedAvailableProviders() } returns emptyList() }
        val engine = AnalyzerEngine(router, mockk())

        val error = runCatching {
            engine.analyzeStyle(face = null, hair = null, shoes = null, clothes = null, occasion = "Work", location = null)
        }.exceptionOrNull()

        assertThat(error).isInstanceOf(IllegalStateException::class.java)
    }

    /** Without the item fields, models reply with plain strings, which cannot be parsed. */
    @Test
    fun analyzeStyle_promptDescribesEveryRequiredItemField() = runTest {
        val input = slot<AiInput>()
        val provider: AiProvider = mockk(relaxed = true) {
            coEvery { execute(capture(input)) } returns Result.failure(IllegalStateException("stop"))
        }
        val router: CapabilityRouter = mockk { coEvery { getRankedAvailableProviders() } returns listOf(provider) }
        mockkStatic(Log::class)
        every { Log.w(any<String>(), any<String>(), any()) } returns 0

        runCatching {
            AnalyzerEngine(router, mockk())
                .analyzeStyle(face = null, hair = null, shoes = null, clothes = null, occasion = "Work", location = null)
        }
        unmockkStatic(Log::class)

        listOf("category", "advice", "recommendedColors", "occasion", "keyPieces", "colorCombinations").forEach {
            assertThat(input.captured.promptString).contains("\"$it\":")
        }
    }
}
