package com.seacatz.data.repository

import com.seacatz.core.database.dao.PreferencesDao
import com.seacatz.core.database.entity.UserPreferencesEntity
import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.model.ForecastHorizon
import com.seacatz.core.domain.model.UnitSystem
import com.seacatz.core.domain.repository.ThemeMode
import com.seacatz.core.domain.repository.UserPreferences
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PreferencesRepositoryImplTest {

    private lateinit var preferencesDao: PreferencesDao
    private lateinit var repository: PreferencesRepositoryImpl

    @BeforeEach
    fun setup() {
        preferencesDao = mockk(relaxed = true)
        repository = PreferencesRepositoryImpl(preferencesDao)
    }

    @Test
    fun `observePreferences emits default preferences when dao returns null`() = runTest {
        every { preferencesDao.observe() } returns flowOf(null)

        val prefs = repository.observePreferences().first()

        assertEquals(UserPreferences(), prefs)
    }

    @Test
    fun `updateSelectedLocation saves new location ID`() = runTest {
        coEvery { preferencesDao.get() } returns null

        repository.updateSelectedLocation("loc-123")

        coVerify {
            preferencesDao.upsert(match { entity ->
                entity.preferencesJson.contains("loc-123")
            })
        }
    }

    @Test
    fun `updateThemeMode updates the theme in JSON`() = runTest {
        coEvery { preferencesDao.get() } returns null

        repository.updateThemeMode(ThemeMode.DARK)

        coVerify {
            preferencesDao.upsert(match { entity ->
                entity.preferencesJson.contains("DARK")
            })
        }
    }
}
