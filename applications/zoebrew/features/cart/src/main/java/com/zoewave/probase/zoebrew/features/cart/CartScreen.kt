package com.zoewave.probase.zoebrew.features.cart

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.model.ServiceMode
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import com.zoewave.probase.zoebrew.model.CartItem
import com.zoewave.probase.zoebrew.model.CartQuote

@Composable
fun CartScreen(
    uiState: CartCheckoutUiState,
    onEvent: (CartEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val quote = uiState.cartQuote
    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(title = "Cart & Checkout", onBackClick = { navTo(ZoeBrewRoute.Back) }) },
        bottomBar = {
            if (quote != null && quote.items.isNotEmpty()) {
                Surface(color = ZoeBrewPalette.CreamBackground, shadowElevation = 8.dp) {
                    ZoeBrewPrimaryButton(
                        text = when {
                            !uiState.isOnline -> "Connect to place your order"
                            quote.locationId == null -> "Choose a store to order"
                            quote.previousUnitPrices.isNotEmpty() -> "Review new prices"
                            uiState.isSubmitting -> "Placing order…"
                            else -> "Place Order"
                        },
                        trailingText = formatUsdCents(quote.totalCents),
                        onClick = { onEvent(CartEvent.PlaceOrder) },
                        enabled = uiState.canCheckout,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        if (quote == null) {
            ZoeBrewEmptyState("Loading your cart…", Modifier.padding(padding))
            return@Scaffold
        }
        if (quote.items.isEmpty()) {
            ZoeBrewEmptyState("Your cart is empty.", Modifier.padding(padding), "Browse Menu", { navTo(ZoeBrewRoute.Menu()) })
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "location") {
                ZoeBrewCard(color = ZoeBrewPalette.StoneSurface) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            listOfNotNull(quote.locationName, quote.serviceMode?.displayLabel).joinToString(" · ").ifEmpty { "No store chosen" },
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall
                        )
                        ZoeBrewTextLink(if (quote.locationId == null) "Choose" else "Change", { navTo(ZoeBrewRoute.Locations) })
                    }
                }
            }
            uiState.checkoutError?.let { item(key = "error") { ZoeBrewNotice(it, tone = NoticeTone.ERROR) } }
            if (quote.previousUnitPrices.isNotEmpty()) {
                item(key = "prices") {
                    ZoeBrewCard(color = ZoeBrewPalette.WarmGold) {
                        Text("Menu prices changed since you added these.", style = MaterialTheme.typography.bodyMedium)
                        ZoeBrewMintPillButton("Accept New Prices", { onEvent(CartEvent.AcceptPrices) })
                    }
                }
            }
            items(quote.items, key = { it.cartItemId }) { item ->
                CartItemCard(
                    item = item,
                    unavailableReason = quote.unavailableItemReasons[item.cartItemId],
                    previousUnitPriceCents = quote.previousUnitPrices[item.cartItemId],
                    onEditClick = { navTo(ZoeBrewRoute.CustomizeDrink(item.productId, editingCartItemId = item.cartItemId)) },
                    onQuantityChange = { onEvent(CartEvent.ChangeQuantity(item, it)) },
                    onRemoveClick = { onEvent(CartEvent.RemoveItem(item)) }
                )
            }
            item(key = "rewards") { RewardsCard(uiState) { onEvent(CartEvent.SelectReward(it)) } }
            item(key = "payment") {
                ZoeBrewCard {
                    ZoeBrewSectionTitle("Payment")
                    ZoeBrewNotice("Demo payment. No card is charged.", tone = NoticeTone.WARNING)
                    uiState.paymentMethods.forEach {
                        ChoiceRow(it.displayName, it.tokenId == uiState.paymentMethod?.tokenId) { onEvent(CartEvent.SelectPayment(it.tokenId)) }
                    }
                }
            }
            item(key = "totals") { TotalsCard(quote, uiState.pointsToEarn) }
            item(key = "terms") {
                Text(
                    "You can cancel an order until preparation starts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoeBrewPalette.MutedText
                )
            }
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartItem,
    unavailableReason: String?,
    previousUnitPriceCents: Long?,
    onEditClick: () -> Unit,
    onQuantityChange: (Int) -> Unit,
    onRemoveClick: () -> Unit
) {
    ZoeBrewCard {
        Row {
            ZoeBrewBeverageImage(
                imageUrl = item.imageUrl,
                blurHash = item.blurHash,
                artworkPaletteKey = item.artworkPaletteKey,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.productName, style = MaterialTheme.typography.titleMedium, color = ZoeBrewPalette.BotanicalText)
                Text(item.customizationSummary, style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.MutedText)
            }
            Spacer(Modifier.width(8.dp))
            Text(formatUsdCents(item.lineTotalCents), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        previousUnitPriceCents?.let {
            Text(
                "Was ${formatUsdCents(it)} each, now ${formatUsdCents(item.unitPriceCents)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
        }
        unavailableReason?.let { ZoeBrewNotice(it, tone = NoticeTone.ERROR) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ZoeBrewTextLink("Edit", onEditClick)
            ZoeBrewTextLink("Remove", onRemoveClick)
            Spacer(Modifier.weight(1f))
            ZoeBrewQuantityStepper(
                quantity = item.quantity,
                itemName = item.productName,
                onDecrease = { onQuantityChange(-1) },
                onIncrease = { onQuantityChange(1) },
                canDecrease = item.quantity > 1
            )
        }
    }
}

@Composable
private fun RewardsCard(uiState: CartCheckoutUiState, onRewardSelect: (String?) -> Unit) {
    ZoeBrewCard(color = ZoeBrewPalette.WarmGold) {
        ZoeBrewSectionTitle("Rewards")
        when {
            uiState.isGuest -> Text("Sign in from the Rewards tab to earn points on your orders.", style = MaterialTheme.typography.bodyMedium)
            uiState.affordableRewards.isEmpty() ->
                Text("${uiState.pointsBalance} pts. Keep earning to unlock a reward.", style = MaterialTheme.typography.bodyMedium)
            else -> {
                ChoiceRow("Don't use a reward", uiState.appliedRewardId == null) { onRewardSelect(null) }
                uiState.affordableRewards.forEach {
                    ChoiceRow("${it.title} (${it.pointsCost} pts)", it.rewardId == uiState.appliedRewardId) { onRewardSelect(it.rewardId) }
                }
            }
        }
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TotalsCard(quote: CartQuote, pointsToEarn: Int) {
    ZoeBrewCard(color = ZoeBrewPalette.StoneSurface) {
        AmountRow("Subtotal", quote.subtotalCents)
        if (quote.rewardDiscountCents > 0) AmountRow(quote.appliedRewardTitle ?: "Reward", -quote.rewardDiscountCents)
        if (quote.locationId != null) AmountRow("Estimated Tax", quote.estimatedTaxCents)
        HorizontalDivider(color = ZoeBrewPalette.BorderSubtle)
        AmountRow(if (quote.locationId != null) "Total" else "Total before tax", quote.totalCents, isTotal = true)
        if (pointsToEarn > 0) {
            Text("You'll earn $pointsToEarn pts", style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.DeepGreen)
        }
    }
}

@Composable
private fun AmountRow(label: String, cents: Long, isTotal: Boolean = false) {
    val style = if (isTotal) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f), style = style)
        Text(formatUsdCents(cents), style = style)
    }
}

// region Previews

private val previewQuote = CartQuote(
    locationId = "preview",
    locationName = "Hayes Valley Beverage House",
    serviceMode = ServiceMode.CAFE_COUNTER_PICKUP,
    items = ZoeBrewSeedCatalog.initialSeedCartItems(),
    subtotalCents = 1420,
    rewardDiscountCents = 200,
    redeemedPoints = 200,
    appliedRewardTitle = "ZoeBrew Rewards ($2.00 Off)",
    estimatedTaxCents = 115,
    totalCents = 1335
)

private val previewState = CartCheckoutUiState(
    cartQuote = previewQuote,
    isGuest = false,
    paymentMethod = ZoeBrewSeedCatalog.paymentMethods.first(),
    affordableRewards = ZoeBrewSeedCatalog.buildDefaultBundle().rewardCatalogue.sortedBy { it.pointsCost }.take(2),
    pointsBalance = 250
)

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CartScreenPreview() {
    ZoeBrewTheme {
        CartScreen(uiState = previewState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CartScreenProblemsPreview() {
    ZoeBrewTheme {
        CartScreen(
            uiState = previewState.copy(
                cartQuote = previewQuote.copy(unavailableItemReasons = mapOf(previewQuote.items.first().cartItemId to "Sold out.")),
                checkoutError = "Your order couldn't be placed.",
                isOnline = false
            ),
            onEvent = {}, navTo = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CartScreenPricesChangedNoStorePreview() {
    ZoeBrewTheme {
        CartScreen(
            uiState = previewState.copy(
                cartQuote = previewQuote.copy(
                    locationId = null,
                    locationName = null,
                    serviceMode = null,
                    previousUnitPrices = mapOf(previewQuote.items.first().cartItemId to 550)
                )
            ),
            onEvent = {}, navTo = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CartScreenEmptyPreview() {
    ZoeBrewTheme {
        CartScreen(uiState = previewState.copy(cartQuote = previewQuote.copy(items = emptyList())), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun CartItemCardPreview() {
    ZoeBrewPreviewSurface {
        val item = previewQuote.items.first()
        CartItemCard(item, unavailableReason = null, previousUnitPriceCents = 550, onEditClick = {}, onQuantityChange = {}, onRemoveClick = {})
        CartItemCard(item, unavailableReason = "Sold out.", previousUnitPriceCents = null, onEditClick = {}, onQuantityChange = {}, onRemoveClick = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun RewardsCardPreview() {
    ZoeBrewPreviewSurface {
        RewardsCard(previewState, onRewardSelect = {})
        RewardsCard(previewState.copy(affordableRewards = emptyList()), onRewardSelect = {})
        RewardsCard(previewState.copy(isGuest = true), onRewardSelect = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ChoiceRowPreview() {
    ZoeBrewPreviewSurface {
        ChoiceRow("Selected", selected = true, onSelect = {})
        ChoiceRow("Not selected", selected = false, onSelect = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun TotalsCardPreview() {
    ZoeBrewPreviewSurface {
        TotalsCard(previewQuote, pointsToEarn = 14)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun AmountRowPreview() {
    ZoeBrewPreviewSurface {
        AmountRow("Subtotal", 1420)
        AmountRow("Total", 1335, isTotal = true)
    }
}

// endregion
