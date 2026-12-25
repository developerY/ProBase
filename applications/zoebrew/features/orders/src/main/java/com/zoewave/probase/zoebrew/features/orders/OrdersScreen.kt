package com.zoewave.probase.zoebrew.features.orders

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.model.Order

@Composable
fun OrdersScreen(
    uiState: OrdersUiState,
    onEvent: (OrdersEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val orders = uiState.visibleOrders
    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(title = "Orders") { ZoeBrewTextLink("Order Help", { navTo(ZoeBrewRoute.Support()) }) } },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrderFilter.entries.forEach { filter ->
                    ZoeBrewSelectChip(filter.label, filter == uiState.filter, { onEvent(OrdersEvent.SelectFilter(filter)) })
                }
            }
            if (orders.isEmpty()) {
                ZoeBrewEmptyState(uiState.filter.emptyMessage, actionLabel = "Browse Menu", onAction = { navTo(ZoeBrewRoute.Menu()) })
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(orders, key = { it.orderId }) { order -> OrderCard(order) { navTo(ZoeBrewRoute.OrderDetail(order.orderId)) } }
                }
            }
        }
    }
}

@Composable
private fun OrderCard(order: Order, onClick: () -> Unit) {
    ZoeBrewCard(onClick = onClick) {
        Text(
            "${order.serviceMode.displayLabel} · ${order.displayOrderNumber}",
            style = MaterialTheme.typography.labelMedium,
            color = ZoeBrewPalette.CoastalTeal
        )
        Text(order.orderStatus.headlineLabel, style = MaterialTheme.typography.titleMedium, color = ZoeBrewPalette.BotanicalText)
        Text(order.locationName, style = MaterialTheme.typography.bodyMedium, color = ZoeBrewPalette.MutedText)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDateTime(order.createdAtEpochMs), style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.MutedText)
            Text(
                "${order.totalItemCount} item${if (order.totalItemCount == 1) "" else "s"} · ${formatUsdCents(order.totalPaidCents)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// region Previews

private val previewOrders = ZoeBrewSeedCatalog.initialSeedOrders()

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OrdersScreenPreview() {
    ZoeBrewTheme {
        OrdersScreen(uiState = OrdersUiState(activeOrders = previewOrders), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OrdersScreenEmptyPreview() {
    ZoeBrewTheme {
        OrdersScreen(uiState = OrdersUiState(filter = OrderFilter.CANCELED), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun OrderCardPreview() {
    ZoeBrewPreviewSurface {
        OrderCard(previewOrders.first(), onClick = {})
    }
}

// endregion
