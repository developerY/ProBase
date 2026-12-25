package com.zoewave.probase.zoebrew.features.cart

import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.data.repository.PlaceOrderResult
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.CartQuote
import com.zoewave.probase.zoebrew.model.CustomerSession
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.RewardsAccount
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CartCheckoutViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val items = ZoeBrewSeedCatalog.initialSeedCartItems()
    private val fullQuote = CartQuote("l", "Store", ServiceMode.WALK_UP_KIOSK, items, 1000, 0, 0, null, 90, 1090)
    private val quote = MutableStateFlow(fullQuote)
    private val online = MutableStateFlow(true)
    private val usedKeys = mutableListOf<String>()
    private val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true) {
        every { cartQuoteFlow } returns quote
        every { rewardsAccountFlow } returns MutableStateFlow(RewardsAccount(250, "", 500, ""))
    }
    private val prefs = mockk<ZoeBrewPreferencesRepository>(relaxed = true) {
        every { customerSessionFlow } returns MutableStateFlow(CustomerSession(false, "", "", "", "", "", true))
        every { selectedPaymentMethodFlow } returns MutableStateFlow(ZoeBrewSeedCatalog.paymentMethods.first())
        every { appliedRewardIdFlow } returns MutableStateFlow(null)
    }
    private val catalog = mockk<ZoeBrewCatalogSyncRepository> {
        every { rewardCatalogueFlow } returns MutableStateFlow(ZoeBrewSeedCatalog.buildDefaultBundle().rewardCatalogue)
        every { isOnlineFlow } returns online
    }
    private val vm by lazy { CartCheckoutViewModel(ordering, prefs, catalog) }

    @Test
    fun `checkout needs items, availability and a connection`() {
        assertTrue(vm.uiState.value.canCheckout)
        quote.value = fullQuote.copy(items = emptyList())
        assertFalse(vm.uiState.value.canCheckout)
        quote.value = fullQuote.copy(unavailableItemReasons = mapOf(items[0].cartItemId to "Sold out."))
        assertFalse(vm.uiState.value.canCheckout)
        quote.value = fullQuote.copy(previousUnitPrices = mapOf(items[0].cartItemId to 1L))
        assertFalse(vm.uiState.value.canCheckout)
        vm.onEvent(CartEvent.AcceptPrices)
        coVerify(exactly = 1) { ordering.acceptCurrentPrices() }
        quote.value = fullQuote.copy(locationId = null)
        assertFalse(vm.uiState.value.canCheckout)
        quote.value = fullQuote
        online.value = false
        assertFalse(vm.uiState.value.canCheckout)
        vm.onEvent(CartEvent.PlaceOrder)
        coVerify(exactly = 0) { ordering.placeOrder(any()) }
    }

    @Test
    fun `only affordable rewards are offered`() {
        assertEquals(listOf(150, 200), vm.uiState.value.affordableRewards.map { it.pointsCost }.sorted())
    }

    @Test
    fun `double tap submits once`() {
        val result = CompletableDeferred<PlaceOrderResult>()
        coEvery { ordering.placeOrder(any()) } coAnswers { result.await() }
        vm.onEvent(CartEvent.PlaceOrder)
        vm.onEvent(CartEvent.PlaceOrder)
        coVerify(exactly = 1) { ordering.placeOrder(any()) }
        assertTrue(vm.uiState.value.isSubmitting)

        result.complete(PlaceOrderResult.Confirmed(mockk<Order> { every { orderId } returns "o1" }))
        assertEquals("o1", vm.uiState.value.confirmedOrderId)
    }

    @Test
    fun `retry reuses the key until the cart changes`() {
        coEvery { ordering.placeOrder(capture(usedKeys)) } returns PlaceOrderResult.ValidationFailed("Nope")
        vm.onEvent(CartEvent.PlaceOrder)
        assertEquals("Nope", vm.uiState.value.checkoutError)
        vm.onEvent(CartEvent.PlaceOrder)
        assertEquals(usedKeys[0], usedKeys[1])

        quote.value = fullQuote.copy(items = items.drop(1))
        vm.onEvent(CartEvent.PlaceOrder)
        assertNotEquals(usedKeys[1], usedKeys[2])
    }

    @Test
    fun `removing an item takes out its whole quantity`() {
        val item = items[0].copy(quantity = 3)
        vm.onEvent(CartEvent.RemoveItem(item))
        coVerify(exactly = 1) { ordering.updateCartItemQuantity(item.cartItemId, -3) }
    }
}
