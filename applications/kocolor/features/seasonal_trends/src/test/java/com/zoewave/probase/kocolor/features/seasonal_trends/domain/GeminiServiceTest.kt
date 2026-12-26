package com.zoewave.probase.kocolor.features.seasonal_trends.domain

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.core.data.repository.AiConfigurationSettings
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class GeminiServiceTest {

    private val aiSettings: AiConfigurationSettings = mockk(relaxed = true)
    private lateinit var geminiService: GeminiService

    @Before
    fun setUp() {
        geminiService = GeminiService(aiSettings)
    }

    @Test
    fun testGenerateContentThrowsWhenAiIsDisabled() = runTest {
        coEvery { aiSettings.isAiEnabledFlow } returns flowOf(false)
        coEvery { aiSettings.useFirebaseVertexAi } returns flowOf(true)

        val exception = assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking {
                geminiService.generateContent("Test seasonal trends prompt")
            }
        }

        assertThat(exception.message).contains("Cloud AI is turned off")
    }

    @Test
    fun testGenerateContentThrowsWhenFirebaseIsTurnedOff() = runTest {
        coEvery { aiSettings.isAiEnabledFlow } returns flowOf(true)
        coEvery { aiSettings.useFirebaseVertexAi } returns flowOf(false)

        val exception = assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking {
                geminiService.generateContent("Test seasonal trends prompt")
            }
        }

        assertThat(exception.message).contains("Cloud AI is turned off")
    }
}
