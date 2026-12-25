package com.zoewave.probase.zoebrew

import com.zoewave.probase.zoebrew.data.repository.StoredData
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCdnSyncOutcome
import com.zoewave.probase.zoebrew.designsystem.components.AppNotice
import com.zoewave.probase.zoebrew.model.AppAvailabilityMode
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class MainViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val mode = MutableStateFlow(AppAvailabilityMode.ONLINE_LIVE)
    private val online = MutableStateFlow(true)
    private val unreadable = MutableStateFlow(emptySet<StoredData>())
    private val lastSync = MutableStateFlow<ZoeBrewCdnSyncOutcome?>(ZoeBrewCdnSyncOutcome.UpToDate(1))
    private val failedSync = ZoeBrewCdnSyncOutcome.CachedFallback(1, "unreachable")
    private val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true) {
        every { availabilityModeFlow } returns mode
        every { isOnlineFlow } returns online
        every { unreadableDataFlow } returns unreadable
        every { lastCdnSyncStatusFlow } returns lastSync
    }

    private fun TestScope.observedViewModel() = MainViewModel(mockk(relaxed = true), catalog).also { vm ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.notice.collect {} }
    }

    @Test
    fun `quiet when all is well, and says so when offline`() = runTest {
        val vm = observedViewModel()
        assertNull(vm.notice.value)
        mode.value = AppAvailabilityMode.OFFLINE_CACHED
        assertEquals(AppNotice.OFFLINE, vm.notice.value)
    }

    @Test
    fun `failed update can be dismissed and comes back if a retry fails`() = runTest {
        lastSync.value = failedSync
        val vm = observedViewModel()
        assertEquals(AppNotice.MENU_NOT_UPDATED, vm.notice.value)
        vm.dismissNotice()
        assertNull(vm.notice.value)

        val sync = CompletableDeferred<ZoeBrewCdnSyncOutcome>()
        coEvery { catalog.syncCatalogFromCdn(force = true) } coAnswers { sync.await() }
        vm.retry()
        vm.retry()
        assertEquals(AppNotice.CHECKING, vm.notice.value)
        sync.complete(failedSync)
        assertEquals(AppNotice.MENU_NOT_UPDATED, vm.notice.value)
        coVerify(exactly = 1) { catalog.syncCatalogFromCdn(force = true) }
    }

    @Test
    fun `failure to load the catalog offers a retry instead of crashing`() = runTest {
        coEvery { catalog.ensureSeeded() } throws IllegalStateException("disk full")
        val vm = observedViewModel()
        assertEquals(AppNotice.MENU_FAILED, vm.notice.value)

        coEvery { catalog.ensureSeeded() } returns Unit
        vm.retry()
        assertNull(vm.notice.value)
    }

    @Test
    fun `unreadable data is shown, menu first`() = runTest {
        unreadable.value = setOf(StoredData.CATALOG, StoredData.PERSONAL)
        val vm = observedViewModel()
        assertEquals(AppNotice.MENU_UNREADABLE, vm.notice.value)
        unreadable.value = setOf(StoredData.PERSONAL)
        assertEquals(AppNotice.PERSONAL_DATA_UNREADABLE, vm.notice.value)
        vm.dismissNotice()
        assertNull(vm.notice.value)
    }
}
