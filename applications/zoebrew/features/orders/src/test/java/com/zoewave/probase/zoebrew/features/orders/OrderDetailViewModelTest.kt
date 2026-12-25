package com.zoewave.probase.zoebrew.features.orders

import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.OrderStatus
import com.zoewave.probase.zoebrew.model.ReorderValidationResult
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OrderDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val order = Order("o1", "ZB-1", "4829", "ZB-PKP-TOKEN", "idk", "loc", "Store", "Addr", ServiceMode.DRIVE_THROUGH, null, emptyList(), 0, 0, 0, 0, 0, 0, "Card", "p", OrderStatus.READY_FOR_ARRIVAL, "Window", "", 0, 0)
    private val orders = MutableStateFlow(listOf(order))
    private val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true) { every { ordersFlow } returns orders }

    private suspend fun viewModel(isDebug: Boolean = false) = OrderDetailViewModel(ordering, isDebug).apply {
        initialize("o1")
        uiState.first { it.order != null }
    }

    @Test
    fun `actions follow the order status`() = runTest {
        val vm = viewModel()
        assertTrue(vm.uiState.value.canConfirmArrival)
        assertFalse(vm.uiState.value.canCancel)

        orders.value = listOf(order.copy(orderStatus = OrderStatus.CONFIRMED))
        assertTrue(vm.uiState.value.canCancel)

        orders.value = listOf(order.copy(orderStatus = OrderStatus.CANCELED))
        assertTrue(vm.uiState.value.canReorder)
        assertTrue("canceled orders have no progress", vm.uiState.value.timeline.isEmpty())
    }

    @Test
    fun `cancel shows the reason when it is refused`() = runTest {
        coEvery { ordering.requestCancelOrder("o1") } returns Result.failure(IllegalStateException("Too late"))
        val vm = viewModel()
        vm.onEvent(OrderDetailEvent.Cancel)
        assertEquals("Too late", vm.uiState.value.message)
    }

    @Test
    fun `reorder offers the cart only when something was added`() = runTest {
        coEvery { ordering.reorderValidated(any()) } returns ReorderValidationResult(0, listOf("Latte"), "Latte unavailable")
        val vm = viewModel()
        vm.onEvent(OrderDetailEvent.Reorder)
        assertEquals("Latte unavailable", vm.uiState.value.message)
        assertFalse(vm.uiState.value.hasReordered)
    }

    @Test
    fun `status simulation never runs in release builds`() = runTest {
        val release = viewModel(isDebug = false)
        assertFalse(release.uiState.value.canSimulateProgress)
        release.onEvent(OrderDetailEvent.SimulateProgress)
        coVerify(exactly = 0) { ordering.advanceOrderLifecycle(any()) }

        viewModel(isDebug = true).onEvent(OrderDetailEvent.SimulateProgress)
        coVerify(exactly = 1) { ordering.advanceOrderLifecycle("o1") }
    }
}
