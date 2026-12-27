package com.zoewave.probase.gotmind.features.calm.data

import com.zoewave.probase.gotmind.data.repository.AppSettingsRepository
import com.zoewave.probase.gotmind.database.dao.CalmDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class CalmRepositoryTest {

    private lateinit var mockAppSettingsRepo: AppSettingsRepository
    private lateinit var mockCalmDao: CalmDao
    private lateinit var repository: CalmRepository

    @Before
    fun setup() {
        mockAppSettingsRepo = mock(AppSettingsRepository::class.java)
        mockCalmDao = mock(CalmDao::class.java)

        `when`(mockAppSettingsRepo.quietStartingBellFlow).thenReturn(flowOf(true))
        `when`(mockAppSettingsRepo.quietEndingBellFlow).thenReturn(flowOf(true))
        `when`(mockAppSettingsRepo.quietBackgroundSoundFlow).thenReturn(flowOf("Ocean Waves"))
        `when`(mockAppSettingsRepo.quietSilentModeFlow).thenReturn(flowOf(false))
        `when`(mockAppSettingsRepo.quietScreenDimmingFlow).thenReturn(flowOf(false))
        `when`(mockAppSettingsRepo.weeklyGoalTargetFlow).thenReturn(flowOf(5))
        `when`(mockAppSettingsRepo.breathingAudioEnabledFlow).thenReturn(flowOf(true))

        `when`(mockCalmDao.getAllSavedMixes()).thenReturn(flowOf(emptyList()))
        `when`(mockCalmDao.getAllFavorites()).thenReturn(flowOf(emptyList()))
        `when`(mockCalmDao.getAllSessions()).thenReturn(flowOf(emptyList()))

        repository = CalmRepository(mockAppSettingsRepo, mockCalmDao)
    }

    @Test
    fun quietTimeSettingsFlowsReturnExpectedValues() = runTest {
        assertEquals(true, repository.quietStartingBell.first())
        assertEquals(true, repository.quietEndingBell.first())
        assertEquals("Ocean Waves", repository.quietBackgroundSound.first())
        assertEquals(false, repository.quietSilentMode.first())
        assertEquals(false, repository.quietScreenDimming.first())
        assertEquals(5, repository.weeklyGoalTarget.first())
        assertEquals(true, repository.breathingAudioEnabled.first())
    }
}
