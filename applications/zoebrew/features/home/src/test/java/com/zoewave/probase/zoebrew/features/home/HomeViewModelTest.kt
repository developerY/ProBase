package com.zoewave.probase.zoebrew.features.home

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.CartQuote
import com.zoewave.probase.zoebrew.model.CustomerSession
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.RewardsAccount
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `HomeUiState is correctly mapped and defaults to empty`() = runTest {
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)

        val emptyQuote = CartQuote("1", "1", ServiceMode.WALK_UP_KIOSK, emptyList(), 0, 0, 0, null, 0, 0, emptyMap())

        every { prefs.customerSessionFlow } returns MutableStateFlow(CustomerSession(true, "", "", "", "", "", false))
        every { ordering.rewardsAccountFlow } returns MutableStateFlow(RewardsAccount(0, "", 0, ""))
        every { ordering.selectedLocationFlow } returns MutableStateFlow(null)
        every { prefs.selectedServiceModeFlow } returns MutableStateFlow(ServiceMode.WALK_UP_KIOSK)
        every { ordering.cartQuoteFlow } returns MutableStateFlow(emptyQuote)
        every { ordering.ordersFlow } returns MutableStateFlow(emptyList())
        every { catalog.productsFlow } returns MutableStateFlow(emptyList())
        every { catalog.academyLessonsFlow } returns MutableStateFlow(emptyList())

        val vm = HomeViewModel(catalog, ordering, prefs)

        vm.uiState.test {
            val state = awaitItem()
            assertEquals(0, state.cartCount)
            assertEquals(0, state.pointsBalance)
            assertEquals(true, state.isLoading)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `refresh catalog delegates force sync to repository`() = runTest {
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)
        val vm = HomeViewModel(catalog, mockk(relaxed = true), mockk(relaxed = true))

        vm.refreshCatalog()
        coVerify(exactly = 1) { catalog.syncCatalogFromCdn(force = true) }
    }
}
