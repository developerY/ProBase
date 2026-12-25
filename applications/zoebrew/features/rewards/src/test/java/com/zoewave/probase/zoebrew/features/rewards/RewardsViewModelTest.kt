package com.zoewave.probase.zoebrew.features.rewards

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.CustomerSession
import com.zoewave.probase.zoebrew.model.RewardsAccount
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RewardsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `states are accurately mapped`() = runTest {
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)

        every { prefs.customerSessionFlow } returns MutableStateFlow(CustomerSession(false, "", "", "", "", "", true))
        every { prefs.appliedRewardIdFlow } returns MutableStateFlow(null)
        every { ordering.rewardsAccountFlow } returns MutableStateFlow(RewardsAccount(420, "Gold", 100, "Free Drink"))
        every { catalog.rewardOffersFlow } returns MutableStateFlow(emptyList())
        every { catalog.rewardCatalogueFlow } returns MutableStateFlow(emptyList())
        every { ordering.pointsTransactionsFlow } returns MutableStateFlow(emptyList())

        val vm = RewardsViewModel(catalog, ordering, prefs)
        vm.uiState.test {
            var state = awaitItem()
            if (state.account == null) state = awaitItem()

            assertFalse(state.isGuest)
            assertEquals(420, state.account?.pointsBalance)
            
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `guest session shows isGuest true`() = runTest {
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)

        every { prefs.customerSessionFlow } returns MutableStateFlow(CustomerSession(true, "", "", "", "", "", true))
        every { prefs.appliedRewardIdFlow } returns MutableStateFlow(null)
        every { ordering.rewardsAccountFlow } returns MutableStateFlow(RewardsAccount(0, "", 0, ""))
        every { catalog.rewardOffersFlow } returns MutableStateFlow(emptyList())
        every { catalog.rewardCatalogueFlow } returns MutableStateFlow(emptyList())
        every { ordering.pointsTransactionsFlow } returns MutableStateFlow(emptyList())

        val vm = RewardsViewModel(catalog, ordering, prefs)
        vm.uiState.test {
            var state = awaitItem()
            if (!state.isGuest) state = awaitItem()

            assertTrue(state.isGuest)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
