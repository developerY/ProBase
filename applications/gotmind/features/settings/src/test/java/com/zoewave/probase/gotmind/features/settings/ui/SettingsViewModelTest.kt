package com.zoewave.probase.gotmind.features.settings.ui

import com.zoewave.probase.gotmind.data.repository.AppSettingsRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val repository = mockk<AppSettingsRepository>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repository.themeSettingsFlow } returns flowOf()
        every { repository.gameSettingsFlow } returns flowOf()
        every { repository.quietStartingBellFlow } returns flowOf(false)
        every { repository.quietEndingBellFlow } returns flowOf(true)
        every { repository.quietScreenDimmingFlow } returns flowOf(true)
        every { repository.weeklyGoalTargetFlow } returns flowOf(7)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `zen settings show the saved values`() = runTest {
        val viewModel = SettingsViewModel(repository, mockk(relaxed = true))
        val expected = ZenSettings(startingBell = false, endingBell = true, screenDimming = true, weeklyGoal = 7)
        assertEquals(expected, viewModel.zenSettings.first { it == expected })
    }

    @Test
    fun `zen setting changes are saved`() = runTest {
        val viewModel = SettingsViewModel(repository, mockk(relaxed = true))
        viewModel.handleEvent(SettingsEvent.SetZenStartingBell(false))
        viewModel.handleEvent(SettingsEvent.SetZenEndingBell(false))
        viewModel.handleEvent(SettingsEvent.SetZenScreenDimming(true))
        viewModel.handleEvent(SettingsEvent.SetZenWeeklyGoal(5))
        coVerify { repository.setQuietStartingBell(false) }
        coVerify { repository.setQuietEndingBell(false) }
        coVerify { repository.setQuietScreenDimming(true) }
        coVerify { repository.setWeeklyGoalTarget(5) }
    }
}
