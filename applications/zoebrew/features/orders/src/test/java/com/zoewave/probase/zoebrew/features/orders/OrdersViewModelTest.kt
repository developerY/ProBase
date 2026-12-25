package com.zoewave.probase.zoebrew.features.orders

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.OrderStatus
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class OrdersViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `orders partition cleanly`() = runTest {
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val active = Order("o1", "N", "1", "q", "idk", "loc", "locN", "add", ServiceMode.WALK_UP_KIOSK, null, emptyList(), 0, 0, 0, 0, 0, 0, "Card", "p", OrderStatus.CONFIRMED, "pt", "", 0, 0)
        val past = active.copy(orderId = "o2", orderStatus = OrderStatus.COMPLETED)
        val canceled = active.copy(orderId = "o3", orderStatus = OrderStatus.CANCELED)

        every { ordering.ordersFlow } returns MutableStateFlow(listOf(active, past, canceled))
        
        val vm = OrdersViewModel(ordering)
        vm.uiState.test {
            var state = awaitItem()
            if (state.activeOrders.isEmpty() && state.pastOrders.isEmpty() && state.canceledOrders.isEmpty()) state = awaitItem()
            assertEquals(1, state.activeOrders.size)
            assertEquals(1, state.pastOrders.size)
            assertEquals(1, state.canceledOrders.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `cancel order delegates to ordering repository`() = runTest {
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val vm = OrdersViewModel(ordering)

        vm.requestCancelOrder("o1")
        coVerify(exactly = 1) { ordering.requestCancelOrder("o1") }
    }

    @Test
    fun `advance order lifecycle delegates to ordering repository`() = runTest {
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val vm = OrdersViewModel(ordering)

        vm.advanceOrderLifecycle("o1")
        coVerify(exactly = 1) { ordering.advanceOrderLifecycle("o1") }
    }
}
