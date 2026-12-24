package com.zoewave.probase.zoebrew.data

import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewBundleVerifier
import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewCdnApi
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.db.ZoeBrewDao
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Test

class FreshInstallSeedingTest {
    @Test
    fun `when demoFixturesEnabled is false, seed only catalog not user data`() = runTest {
        val dao = mockk<ZoeBrewDao>(relaxed = true)
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val api = mockk<ZoeBrewCdnApi>(relaxed = true)
        val verifier = mockk<ZoeBrewBundleVerifier>(relaxed = true)
        
        coEvery { dao.getProductCount() } returns 0

        val repo = ZoeBrewCatalogSyncRepository(
            dao = dao,
            preferencesRepository = prefs,
            cdnApi = api,
            bundleVerifier = verifier,
            json = Json,
            monitor = mockk<com.zoewave.probase.zoebrew.data.repository.DataCorruptionMonitor>(relaxed = true),
            connectivityMonitor = mockk(relaxed = true),
            demoFixturesEnabled = false,
            ioDispatcher = kotlinx.coroutines.Dispatchers.Unconfined
        )

        repo.ensureSeeded()

        coVerify(exactly = 1) { dao.replaceCatalog(any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { dao.upsertCartItem(any()) }
        coVerify(exactly = 0) { dao.upsertOrder(any()) }
    }
}
