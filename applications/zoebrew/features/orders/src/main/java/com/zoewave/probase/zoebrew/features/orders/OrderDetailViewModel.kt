package com.zoewave.probase.zoebrew.features.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.OrderStatus
import com.zoewave.probase.zoebrew.model.OrderTimelineStep
import com.zoewave.probase.zoebrew.model.ServiceMode
import javax.inject.Named

data class OrderDetailUiState(
    val order: Order? = null,
    val timeline: List<OrderTimelineStep> = emptyList(),
    val message: String? = null,
    val hasReordered: Boolean = false,
    val canSimulateProgress: Boolean = false,
    val isLoading: Boolean = true
) {
    val canCancel: Boolean
        get() = order?.orderStatus == OrderStatus.CONFIRMED || order?.orderStatus == OrderStatus.QUEUED
    val canConfirmArrival: Boolean
        get() = order?.serviceMode == ServiceMode.DRIVE_THROUGH && order.orderStatus == OrderStatus.READY_FOR_ARRIVAL
    val canReorder: Boolean
        get() = order != null && !order.orderStatus.isActive
}

sealed interface OrderDetailEvent {
    data object Cancel : OrderDetailEvent
    data object Reorder : OrderDetailEvent
    data object SimulateProgress : OrderDetailEvent
}

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val ordering: ZoeBrewOrderingRepository,
    @Named("isDebug") private val isDebug: Boolean
) : ViewModel() {
    private data class Feedback(val message: String? = null, val hasReordered: Boolean = false)

    private val orderId = MutableStateFlow<String?>(null)
    private val feedback = MutableStateFlow(Feedback())

    fun initialize(orderId: String) { this.orderId.value = orderId }

    val uiState = combine(ordering.ordersFlow, orderId, feedback) { orders, id, current ->
        val order = orders.firstOrNull { it.orderId == id }
        OrderDetailUiState(
            order = order,
            timeline = order?.takeIf { !it.orderStatus.isCanceledOrRefunded }?.let(ordering::buildTimelineFor).orEmpty(),
            message = current.message,
            hasReordered = current.hasReordered,
            canSimulateProgress = isDebug && order?.orderStatus?.isActive == true &&
                order.orderStatus != OrderStatus.READY_FOR_ARRIVAL,
            isLoading = id == null
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, OrderDetailUiState())

    private fun cancelOrder() = withOrder { order ->
        val error = ordering.requestCancelOrder(order.orderId).exceptionOrNull()
        feedback.value = Feedback(message = if (error == null) "Your order was canceled." else error.message)
    }

    private fun reorder() = withOrder { order ->
        val result = ordering.reorderValidated(order.items)
        feedback.value = Feedback(message = result.message, hasReordered = result.addedItemsCount > 0)
    }

    /** Stands in for store status updates until there is a backend. Debug builds only. */
    private fun simulateProgress() = withOrder { if (isDebug) ordering.advanceOrderLifecycle(it.orderId) }

    private fun withOrder(block: suspend (Order) -> Unit) {
        val order = uiState.value.order ?: return
        viewModelScope.launch { block(order) }
    }

    fun onEvent(event: OrderDetailEvent) {
        when (event) {
            OrderDetailEvent.Cancel -> cancelOrder()
            OrderDetailEvent.Reorder -> reorder()
            OrderDetailEvent.SimulateProgress -> simulateProgress()
        }
    }
}
