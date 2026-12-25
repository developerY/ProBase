package com.zoewave.probase.zoebrew.features.orders

import kotlinx.coroutines.launch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.Order
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*

data class OrdersUiState(
    val activeOrders: List<Order> = emptyList(),
    val pastOrders: List<Order> = emptyList(),
    val canceledOrders: List<Order> = emptyList()
)

@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {
    val uiState = ordering.ordersFlow.map { orders ->
        OrdersUiState(
            activeOrders = orders.filter { it.orderStatus.isActive },
            pastOrders = orders.filter { it.orderStatus == com.zoewave.probase.zoebrew.model.OrderStatus.COMPLETED },
            canceledOrders = orders.filter { it.orderStatus.isCanceledOrRefunded }
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, OrdersUiState())

    fun requestCancelOrder(orderId: String) {
        viewModelScope.launch {
            ordering.requestCancelOrder(orderId)
        }
    }

    fun advanceOrderLifecycle(orderId: String) {
        viewModelScope.launch {
            ordering.advanceOrderLifecycle(orderId)
        }
    }
}
