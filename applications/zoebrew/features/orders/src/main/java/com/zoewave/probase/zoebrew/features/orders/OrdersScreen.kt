package com.zoewave.probase.zoebrew.features.orders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.model.Order

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    uiState: OrdersUiState = OrdersUiState(),
    onOrderClick: (String) -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Orders") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ZoeBrewPalette.CreamBackground,
                    titleContentColor = ZoeBrewPalette.DeepGreen
                )
            )
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { paddingValues ->
        val orders = uiState.activeOrders + uiState.pastOrders
        if (orders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("No orders yet.", color = ZoeBrewPalette.MutedText)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(orders) { order ->
                    OrderCard(order)
                }
            }
        }
    }
}

@Composable
private fun OrderCard(order: Order) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ZoeBrewPalette.StoneSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = order.locationName,
                        style = MaterialTheme.typography.titleMedium,
                        color = ZoeBrewPalette.BotanicalText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = order.orderStatus.headlineLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZoeBrewPalette.MutedText
                    )
                }
                Text(
                    text = "\$${order.totalPaidCents / 100.0}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ZoeBrewPalette.DeepGreen
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Order ${order.displayOrderNumber}",
                style = MaterialTheme.typography.labelSmall,
                color = ZoeBrewPalette.MutedText
            )
        }
    }
}
