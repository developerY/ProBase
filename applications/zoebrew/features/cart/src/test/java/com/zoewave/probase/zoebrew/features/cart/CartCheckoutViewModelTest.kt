package com.zoewave.probase.zoebrew.features.cart

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.data.repository.PlaceOrderResult
import com.zoewave.probase.zoebrew.model.*
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CartCheckoutViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `checkout button disabled when cart empty or unavailable or submitting`() = runTest {
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)

        val emptyQuote = CartQuote(
            locationId = "loc_1", locationName = "Loc 1", serviceMode = ServiceMode.WALK_UP_KIOSK,
            items = emptyList(), subtotalCents = 0, rewardDiscountCents = 0, redeemedPoints = 0,
            appliedRewardTitle = null, estimatedTaxCents = 0, totalCents = 0, unavailableItemReasons = emptyMap()
        )
        every { ordering.cartQuoteFlow } returns MutableStateFlow(emptyQuote)
        every { prefs.customerSessionFlow } returns MutableStateFlow(CustomerSession(true, "", "", "", "", "", true))
        every { prefs.selectedPaymentMethodFlow } returns MutableStateFlow(PaymentMethodOption("tok", "Card", "", false))
        every { catalog.rewardCatalogueFlow } returns MutableStateFlow(emptyList())
        every { prefs.rewardsAccountFlow } returns MutableStateFlow(RewardsAccount(0, "", 0, ""))

        val vm = CartCheckoutViewModel(ordering, prefs, catalog)
        
        vm.uiState.test {
            var state = awaitItem()
            if (state.cartQuote == null) state = awaitItem()

            assertFalse(state.canCheckout)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `select reward delegates to preferences repository`() = runTest {
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true)
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)

        val vm = CartCheckoutViewModel(ordering, prefs, catalog)
        vm.selectReward("rew_1")
        coVerify(exactly = 1) { prefs.setAppliedRewardId("rew_1") }

        vm.selectReward(null)
        coVerify(exactly = 1) { prefs.setAppliedRewardId(null) }
    }
}
