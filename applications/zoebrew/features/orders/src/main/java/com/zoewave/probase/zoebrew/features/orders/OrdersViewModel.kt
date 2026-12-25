package com.zoewave.probase.zoebrew.features.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.Order
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*

enum class OrderFilter(val label: String, val emptyMessage: String) {
    ACTIVE("Active", "No active orders."),
    PAST("Past", "No past orders yet."),
    CANCELED("Canceled", "No canceled orders.")
}

data class OrdersUiState(
    val filter: OrderFilter = OrderFilter.ACTIVE,
    val activeOrders: List<Order> = emptyList(),
    val pastOrders: List<Order> = emptyList(),
    val canceledOrders: List<Order> = emptyList()
) {
    val visibleOrders: List<Order>
        get() = when (filter) {
            OrderFilter.ACTIVE -> activeOrders
            OrderFilter.PAST -> pastOrders
            OrderFilter.CANCELED -> canceledOrders
        }
}

sealed interface OrdersEvent {
    data class SelectFilter(val filter: OrderFilter) : OrdersEvent
}

@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {
    private val filter = MutableStateFlow(OrderFilter.ACTIVE)

    val uiState = combine(ordering.ordersFlow, filter) { orders, selected ->
        OrdersUiState(
            filter = selected,
            activeOrders = orders.filter { it.orderStatus.isActive },
            pastOrders = orders.filter { it.orderStatus == com.zoewave.probase.zoebrew.model.OrderStatus.COMPLETED },
            canceledOrders = orders.filter { it.orderStatus.isCanceledOrRefunded }
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, OrdersUiState())

    fun onEvent(event: OrdersEvent) {
        when (event) {
            is OrdersEvent.SelectFilter -> filter.value = event.filter
        }
    }
}
