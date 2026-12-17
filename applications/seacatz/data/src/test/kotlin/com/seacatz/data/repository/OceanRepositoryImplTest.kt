package com.seacatz.data.repository

import com.seacatz.core.database.dao.LocationDao
import com.seacatz.core.database.dao.SnapshotCacheDao
import com.seacatz.core.database.entity.CachedSnapshotEntity
import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.LocationType
import com.seacatz.core.domain.model.OceanSnapshot
import com.seacatz.core.network.adapter.OpenMeteoProviderAdapter
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class OceanRepositoryImplTest {

    private lateinit var snapshotCacheDao: SnapshotCacheDao
    private lateinit var locationDao: LocationDao
    private lateinit var openMeteoAdapter: OpenMeteoProviderAdapter
    private lateinit var repository: OceanRepositoryImpl

    @BeforeEach
    fun setup() {
        snapshotCacheDao = mockk(relaxed = true)
        locationDao = mockk(relaxed = true)
        openMeteoAdapter = mockk(relaxed = true)
        repository = OceanRepositoryImpl(snapshotCacheDao, locationDao, openMeteoAdapter)
    }

    @Test
    fun `clearCache calls dao clearAll`() = runTest {
        repository.clearCache()
        coVerify(exactly = 1) { snapshotCacheDao.clearAll() }
    }

    @Test
    fun `refreshSnapshot fails falls back to offline marked snapshot`() = runTest {
        val location = CoastalLocation(
            id = "loc-1", name = "Test", region = "Test", country = "Spain",
            latitude = 0.0, longitude = 0.0, timezoneId = "UTC", locationType = LocationType.VERIFIED_LAUNCH,
            isVerified = true
        )

        coEvery {
            openMeteoAdapter.fetchOceanSnapshot(any(), any(), any(), any(), any())
        } returns Result.failure(Exception("Network error"))

        coEvery { snapshotCacheDao.getByLocationId("loc-1") } returns null

        val result = repository.refreshSnapshot(location)

        assertTrue(result.isFailure)
        coVerify { snapshotCacheDao.upsert(match { it.snapshotJson.contains("\"isCachedOffline\":true") }) }
    }
}
