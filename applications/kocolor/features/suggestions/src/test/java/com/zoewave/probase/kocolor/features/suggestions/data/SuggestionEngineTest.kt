package com.zoewave.probase.kocolor.features.suggestions.data

import android.os.Process
import android.os.StrictMode
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.core.model.ritual.FashionProfile
import com.zoewave.probase.core.model.ritual.SeasonalType
import com.zoewave.probase.core.model.ritual.Undertone
import com.zoewave.probase.kocolor.data.usecase.CapabilityRouter
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class SuggestionEngineTest {

    private val capabilityRouter: CapabilityRouter = mockk()
    private lateinit var engine: SuggestionEngine

    @Before
    fun setUp() {
        mockkStatic(Process::class)
        mockkStatic(StrictMode::class)
        every { Process.myPid() } returns 1234
        every { StrictMode.allowThreadDiskReads() } returns mockk(relaxed = true)
        every { StrictMode.setThreadPolicy(any()) } returns Unit
        engine = SuggestionEngine(capabilityRouter)
    }

    @Test
    fun getPersonalizedAdvice_throwsWhenNoProviderIsAvailable() = runTest {
        coEvery { capabilityRouter.getRankedAvailableProviders() } returns emptyList()
        val profile = FashionProfile(seasonalType = SeasonalType.SUMMER, undertone = Undertone.COOL)

        val error = runCatching { engine.getPersonalizedAdvice(profile, "Date Night") }.exceptionOrNull()

        assertThat(error).isInstanceOf(IllegalStateException::class.java)
    }
}
