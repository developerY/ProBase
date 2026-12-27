package com.zoewave.probase.kocolor.mobile.features.settings.ui

import android.util.Log
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.kocolor.db.KoColorSettings
import com.zoewave.probase.kocolor.mobile.features.settings.data.AppInstanceIdProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val settings: KoColorSettings = mockk {
        every { appThemeFlow } returns flowOf("DARK")
        every { colorPaletteFlow } returns flowOf("CLASSIC")
        every { temperatureUnitFlow } returns flowOf("CELSIUS")
        every { hydrationGoalFlow } returns flowOf(2.0)
    }
    private val idProvider: AppInstanceIdProvider = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkStatic(Log::class)
        every { Log.w(any<String>(), any<String>(), any()) } returns 0
    }

    @After
    fun tearDown() {
        unmockkStatic(Log::class)
        Dispatchers.resetMain()
    }

    private suspend fun resolvedState(): SettingsUiState =
        SettingsViewModel(settings, mockk(), mockk(), idProvider)
            .uiState.first { it.appInstanceId != AppInstanceIdState.Loading }

    @Test
    fun appInstanceId_isShownWhenAvailable() = runTest {
        coEvery { idProvider.getAppInstanceId() } returns "abc123"
        assertThat(resolvedState().appInstanceId).isEqualTo(AppInstanceIdState.Available("abc123"))
    }

    @Test
    fun appInstanceId_isUnavailableWhenNull() = runTest {
        coEvery { idProvider.getAppInstanceId() } returns null
        assertThat(resolvedState().appInstanceId).isEqualTo(AppInstanceIdState.Unavailable)
    }

    @Test
    fun appInstanceId_failureDoesNotBreakOtherSettings() = runTest {
        coEvery { idProvider.getAppInstanceId() } throws IllegalStateException("no Firebase")
        val state = resolvedState()
        assertThat(state.appInstanceId).isEqualTo(AppInstanceIdState.Unavailable)
        assertThat(state.currentTheme).isEqualTo("DARK")
    }
}
