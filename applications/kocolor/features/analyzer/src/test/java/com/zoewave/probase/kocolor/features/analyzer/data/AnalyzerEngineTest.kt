package com.zoewave.probase.kocolor.features.analyzer.data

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
        val engine = AnalyzerEngine(router)

        assertThat(engine.canAnalyzeProductPhotos()).isFalse()
        assertThat(engine.analyzeCosmeticProduct(photo)).isNull()
        coVerify(exactly = 0) { cloud.execute(any()) }
    }
}
