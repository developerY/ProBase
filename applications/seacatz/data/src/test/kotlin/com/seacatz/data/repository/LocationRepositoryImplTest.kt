package com.seacatz.data.repository

import com.seacatz.core.database.dao.LocationDao
import com.seacatz.core.database.entity.SavedLocationEntity
import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.LocationType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class LocationRepositoryImplTest {

    private lateinit var locationDao: LocationDao
    private lateinit var repository: LocationRepositoryImpl

    @BeforeEach
    fun setup() {
        locationDao = mockk(relaxed = true)
        repository = LocationRepositoryImpl(locationDao)
    }

    @Test
    fun `getLocation returns null if not in database and ensures seeded`() = runTest {
        coEvery { locationDao.count() } returns 0
        coEvery { locationDao.getById("loc-1") } returns null

        val result = repository.getLocation("loc-1")

        assertNull(result)
        coVerify { locationDao.upsertAll(any()) }
    }

    @Test
    fun `saveUserPin generates new id and inserts into dao`() = runTest {
        val pin = repository.saveUserPin(
            name = "My Pin",
            region = "My Region",
            latitude = 12.3,
            longitude = 45.6,
            timezoneId = "UTC",
            notes = "Test Note"
        )

        assertNotNull(pin.id)
        assertEquals("My Pin", pin.name)
        assertEquals(LocationType.USER_PIN, pin.locationType)

        coVerify {
            locationDao.upsert(match { entity ->
                entity.id == pin.id && entity.isFavorite
            })
        }
    }
}
