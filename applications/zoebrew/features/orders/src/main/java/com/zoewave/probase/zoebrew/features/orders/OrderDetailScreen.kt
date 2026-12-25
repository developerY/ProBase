package com.zoewave.probase.zoebrew.features.orders

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.OrderStatus
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.QrScanPurpose
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.OrderTimelineStep

@Composable
fun OrderDetailScreen(
    uiState: OrderDetailUiState,
    onEvent: (OrderDetailEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCancelDialog by rememberSaveable { mutableStateOf(false) }
    val order = uiState.order
    Scaffold(
        modifier = modifier,
        topBar = {
            ZoeBrewTopBar(title = "Order", onBackClick = { navTo(ZoeBrewRoute.Back) }) {
                if (order != null) ZoeBrewTextLink("Order Help", { navTo(ZoeBrewRoute.Support(order.displayOrderNumber)) })
            }
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        if (order == null) {
            ZoeBrewEmptyState(if (uiState.isLoading) "Loading…" else "This order isn't on this phone.", Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "${order.serviceMode.displayLabel} · ${order.displayOrderNumber}",
                style = MaterialTheme.typography.labelMedium,
                color = ZoeBrewPalette.CoastalTeal
            )
            Text(order.orderStatus.headlineLabel, style = MaterialTheme.typography.headlineMedium, color = ZoeBrewPalette.DeepGreen)
            Text(
                "${order.locationName} · ${order.locationAddress}\n${formatDateTime(order.createdAtEpochMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = ZoeBrewPalette.MutedText
            )
            uiState.message?.let { ZoeBrewNotice(it) }
            if (uiState.hasReordered) ZoeBrewPrimaryButton("View Cart", { navTo(ZoeBrewRoute.CartCheckout) })

            if (order.orderStatus.isActive) PickupCard(order)
            if (uiState.timeline.isNotEmpty()) {
                ZoeBrewCard { uiState.timeline.forEach { TimelineRow(it) } }
            }
            if (uiState.canConfirmArrival) {
                ZoeBrewNotice("For your safety, use your phone only when you are parked or fully stopped.")
                ZoeBrewPrimaryButton(
                    text = "I've Arrived",
                    onClick = { navTo(ZoeBrewRoute.QrScanner(QrScanPurpose.DRIVE_THROUGH_ARRIVAL, order.orderId)) },
                    leadingIcon = ZoeBrewIcons.QrCode
                )
            }
            ReceiptCard(order)
            if (uiState.canReorder && !uiState.hasReordered) ZoeBrewPrimaryButton("Reorder", { onEvent(OrderDetailEvent.Reorder) })
            if (uiState.canCancel) ZoeBrewOutlinedButton("Cancel Order", { showCancelDialog = true })
            if (uiState.canSimulateProgress) ZoeBrewTextLink("Debug: simulate next status", { onEvent(OrderDetailEvent.SimulateProgress) })
        }
    }
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel this order?") },
            text = { Text("This can't be undone.") },
            confirmButton = { ZoeBrewTextLink("Cancel Order", { showCancelDialog = false; onEvent(OrderDetailEvent.Cancel) }) },
            dismissButton = { ZoeBrewTextLink("Keep Order", { showCancelDialog = false }) }
        )
    }
}

@Composable
private fun PickupCard(order: Order) {
    ZoeBrewCard(color = ZoeBrewPalette.StoneSurface) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("PICKUP CODE", style = MaterialTheme.typography.labelMedium, color = ZoeBrewPalette.MutedText)
                Text(order.pickupCode, style = MaterialTheme.typography.displaySmall, color = ZoeBrewPalette.DeepGreen)
                Text(order.pickupPointLabel, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.width(12.dp))
            ZoeBrewQrCode(order.rotatingQrToken, "Pickup QR code", Modifier.size(150.dp))
        }
        Text(order.pickupInstructions, style = MaterialTheme.typography.bodyMedium, color = ZoeBrewPalette.MutedText)
    }
}

@Composable
private fun TimelineRow(step: OrderTimelineStep) {
    val isReached = step.isCompleted || step.isCurrent
    val state = if (step.isCurrent) "current step" else if (step.isCompleted) "done" else "not started"
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "${step.label}, $state" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            if (step.isCompleted) ZoeBrewIcons.CheckCircle else ZoeBrewIcons.Cup,
            contentDescription = null,
            tint = if (isReached) ZoeBrewPalette.DeepGreen else ZoeBrewPalette.MutedText,
            modifier = Modifier.size(18.dp)
        )
        Text(
            step.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (step.isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isReached) ZoeBrewPalette.BotanicalText else ZoeBrewPalette.MutedText
        )
    }
}

@Composable
private fun ReceiptCard(order: Order) {
    ZoeBrewCard {
        ZoeBrewSectionTitle("Receipt")
        order.items.forEach { item ->
            ReceiptRow("${item.quantity}× ${item.productName}", formatUsdCents(item.lineTotalCents))
            Text(item.customizationSummary, style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.MutedText)
        }
        HorizontalDivider(color = ZoeBrewPalette.BorderSubtle)
        ReceiptRow("Subtotal", formatUsdCents(order.subtotalCents))
        if (order.discountCents > 0) ReceiptRow("Reward (${order.pointsRedeemed} pts)", formatUsdCents(-order.discountCents))
        ReceiptRow("Tax", formatUsdCents(order.taxCents))
        ReceiptRow("Total", formatUsdCents(order.totalPaidCents), isBold = true)
        Text("Demo payment · ${order.paymentMethodLabel} was not charged", style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.MutedText)
        if (order.pointsEarned > 0) Text("+${order.pointsEarned} pts earned", style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.DeepGreen)
    }
}

@Composable
private fun ReceiptRow(label: String, amount: String, isBold: Boolean = false) {
    val weight = if (isBold) FontWeight.Bold else FontWeight.Normal
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = weight)
        Text(amount, style = MaterialTheme.typography.bodyMedium, fontWeight = weight)
    }
}

// region Previews

private val previewOrder = ZoeBrewSeedCatalog.initialSeedOrders().first().copy(
    serviceMode = ServiceMode.DRIVE_THROUGH,
    orderStatus = OrderStatus.READY_FOR_ARRIVAL
)

private val previewState = OrderDetailUiState(
    order = previewOrder,
    timeline = listOf(
        OrderTimelineStep("Order confirmed & queued", isCompleted = true, isCurrent = false),
        OrderTimelineStep("Ready for arrival", isCompleted = false, isCurrent = true),
        OrderTimelineStep("Collected", isCompleted = false, isCurrent = false)
    ),
    isLoading = false
)

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OrderDetailScreenReadyForArrivalPreview() {
    ZoeBrewTheme {
        OrderDetailScreen(uiState = previewState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OrderDetailScreenCanceledPreview() {
    ZoeBrewTheme {
        OrderDetailScreen(
            uiState = OrderDetailUiState(
                order = previewOrder.copy(orderStatus = OrderStatus.CANCELED),
                message = "Your order was canceled.",
                isLoading = false
            ),
            onEvent = {}, navTo = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OrderDetailScreenMissingPreview() {
    ZoeBrewTheme {
        OrderDetailScreen(uiState = OrderDetailUiState(isLoading = false), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun PickupCardPreview() {
    ZoeBrewPreviewSurface {
        PickupCard(previewOrder)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun TimelineRowPreview() {
    ZoeBrewPreviewSurface {
        previewState.timeline.forEach { TimelineRow(it) }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ReceiptCardPreview() {
    ZoeBrewPreviewSurface {
        ReceiptCard(previewOrder)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ReceiptRowPreview() {
    ZoeBrewPreviewSurface {
        ReceiptRow("Subtotal", "$6.25")
        ReceiptRow("Total", "$6.84", isBold = true)
    }
}

// endregion
