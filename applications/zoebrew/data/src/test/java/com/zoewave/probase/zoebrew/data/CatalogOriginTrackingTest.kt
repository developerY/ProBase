package com.zoewave.probase.zoebrew.data

import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewBundleVerifier
import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewCdnApi
import com.zoewave.probase.zoebrew.data.monitor.ConnectivityMonitor
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.db.ZoeBrewDao
import com.zoewave.probase.zoebrew.model.AppAvailabilityMode
import com.zoewave.probase.zoebrew.model.CatalogOrigin
import com.zoewave.probase.zoebrew.model.SignedPayloadEnvelope
import com.zoewave.probase.zoebrew.model.ZoeBrewCatalogBundle
import com.zoewave.probase.zoebrew.model.ZoeBrewPackInfo
import com.zoewave.probase.zoebrew.model.ZoeBrewPackManifest
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.data.repository.DataCorruptionMonitor
import com.zoewave.probase.zoebrew.data.repository.StoredData

class CatalogOriginTrackingTest {
    private val origin = MutableStateFlow(CatalogOrigin.NONE)
    private val seedRevision = MutableStateFlow(ZoeBrewSeedCatalog.REVISION)
    private val monitor = DataCorruptionMonitor()
    private val online = MutableStateFlow(true)
    private val dao = mockk<ZoeBrewDao>(relaxed = true)
    private val api = mockk<ZoeBrewCdnApi>()
    private val verifier = mockk<ZoeBrewBundleVerifier>()
    private val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true) {
        every { catalogOriginFlow } returns origin
        every { syncedCatalogVersionFlow } returns flowOf(1)
        every { seedRevisionFlow } returns seedRevision
        coEvery { setSeedRevision(any()) } answers { seedRevision.value = firstArg() }
        coEvery { setCatalogOrigin(any()) } answers { origin.value = firstArg() }
    }
    private val connectivity = mockk<ConnectivityMonitor> { every { isOnlineFlow } returns online }

    private fun repository() = ZoeBrewCatalogSyncRepository(
        dao = dao,
        preferencesRepository = prefs,
        cdnApi = api,
        bundleVerifier = verifier,
        monitor = monitor,
        connectivityMonitor = connectivity,
        json = Json,
        ioDispatcher = Dispatchers.Unconfined
    )

    @Test
    fun `seeding leaves first-boot mode`() = runTest {
        coEvery { dao.getProductCount() } returns 0
        val repo = repository()
        assertEquals(AppAvailabilityMode.OFFLINE_FIRST_BOOT, repo.availabilityModeFlow.first())

        repo.ensureSeeded()

        assertEquals(CatalogOrigin.ALPHA_LOCAL_SEED, origin.value)
        assertEquals(AppAvailabilityMode.ONLINE_LIVE, repo.availabilityModeFlow.first())
        online.value = false
        assertEquals(AppAvailabilityMode.OFFLINE_CACHED, repo.availabilityModeFlow.first())
    }

    @Test
    fun `existing catalog without an origin is repaired`() = runTest {
        coEvery { dao.getProductCount() } returns 11

        repository().ensureSeeded()

        assertEquals(CatalogOrigin.ALPHA_LOCAL_SEED, origin.value)
        coVerify(exactly = 0) { dao.replaceCatalog(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `older bundled catalog is replaced once`() = runTest {
        coEvery { dao.getProductCount() } returns 11
        origin.value = CatalogOrigin.ALPHA_LOCAL_SEED
        seedRevision.value = 1

        repository().ensureSeeded()
        repository().ensureSeeded()

        coVerify(exactly = 1) { dao.replaceCatalog(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `retry restores an unreadable bundled catalog when offline`() = runTest {
        coEvery { dao.getProductCount() } returns 11
        coEvery { api.getManifestRaw(any()) } throws java.io.IOException("offline")
        origin.value = CatalogOrigin.ALPHA_LOCAL_SEED
        monitor.reportCorruption(IllegalStateException("bad row"), StoredData.CATALOG)

        repository().syncCatalogFromCdn(force = true)

        coVerify(exactly = 1) { dao.replaceCatalog(any(), any(), any(), any(), any()) }
        assertTrue(monitor.unreadableDataFlow.value.isEmpty())
    }

    @Test
    fun `seeding again does not downgrade a verified catalog`() = runTest {
        coEvery { dao.getProductCount() } returns 11
        origin.value = CatalogOrigin.VERIFIED_CDN

        repository().ensureSeeded()

        assertEquals(CatalogOrigin.VERIFIED_CDN, origin.value)
    }

    @Test
    fun `successful download marks the catalog verified`() = runTest {
        coEvery { dao.getProductCount() } returns 11
        origin.value = CatalogOrigin.ALPHA_LOCAL_SEED
        val pack = mockk<ZoeBrewPackInfo> {
            every { version } returns 2
            every { endpoint } returns "catalog.kpkg"
        }
        val manifest = mockk<ZoeBrewPackManifest> {
            every { packs } returns listOf(pack)
            every { keyId } returns "test-key"
        }
        val envelope = mockk<SignedPayloadEnvelope<ZoeBrewPackManifest>> { every { data } returns manifest }
        val bundle = mockk<ZoeBrewCatalogBundle>(relaxed = true) { every { catalogVersion } returns 2 }
        coEvery { api.getManifestRaw(any()) } answers { "{}".toResponseBody() }
        coEvery { api.downloadPackageBinary(any()) } answers { "x".toResponseBody() }
        every { verifier.verifyAndDecodeManifest(any()) } returns envelope
        every { verifier.verifyAndDecodePackage(any(), any(), any()) } returns bundle

        repository().syncCatalogFromCdn()

        assertEquals(CatalogOrigin.VERIFIED_CDN, origin.value)
    }
}
