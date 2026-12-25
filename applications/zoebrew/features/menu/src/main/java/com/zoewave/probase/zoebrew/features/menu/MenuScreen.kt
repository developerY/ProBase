package com.zoewave.probase.zoebrew.features.menu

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
import androidx.compose.foundation.lazy.LazyRow
import com.zoewave.probase.zoebrew.model.DietaryLabel
import com.zoewave.probase.zoebrew.model.Product

private val DietaryFilters = listOf(
    DietaryLabel.DAIRY_FREE, DietaryLabel.VEGAN, DietaryLabel.CAFFEINE_FREE, DietaryLabel.GLUTEN_FREE
)

@Composable
fun MenuScreen(
    uiState: MenuUiState,
    onEvent: (MenuEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(title = "Menu") },
        bottomBar = {
            if (uiState.cartCount > 0) {
                ZoeBrewPrimaryButton(
                    text = "View Cart (${uiState.cartCount})",
                    trailingText = formatUsdCents(uiState.cartSubtotalCents),
                    onClick = { navTo(ZoeBrewRoute.CartCheckout) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "filters") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (uiState.locationLabel.isNotEmpty()) {
                        ZoeBrewTextLink(uiState.locationLabel, { navTo(ZoeBrewRoute.Locations) }, Modifier.padding(horizontal = 4.dp))
                    }
                    ZoeBrewTextField(
                        initialValue = uiState.searchQuery,
                        onValueChange = { onEvent(MenuEvent.SearchChanged(it)) },
                        label = "Search drinks",
                        leadingIcon = { Icon(ZoeBrewIcons.Search, contentDescription = null, Modifier.size(18.dp)) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item { ZoeBrewSelectChip("All", uiState.selectedCategory == null, { onEvent(MenuEvent.SelectCategory(null)) }) }
                        items(uiState.categories) {
                            ZoeBrewSelectChip(it.shortChipLabel, uiState.selectedCategory == it, { onEvent(MenuEvent.SelectCategory(it)) })
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(DietaryFilters) {
                            ZoeBrewSelectChip(it.label, it in uiState.activeDietaryFilters, { onEvent(MenuEvent.ToggleDietaryFilter(it)) })
                        }
                    }
                }
            }
            uiState.stationInterruptionNotice?.let {
                item(key = "notice") { ZoeBrewNotice(it, Modifier.padding(horizontal = 16.dp), NoticeTone.WARNING) }
            }
            items(uiState.products, key = { it.productId }) { product ->
                ProductMenuCard(product, { navTo(ZoeBrewRoute.CustomizeDrink(product.productId)) }, Modifier.padding(horizontal = 16.dp))
            }
            if (uiState.products.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = if (uiState.isLoading) "Loading menu…" else "Nothing matches. Try clearing a filter.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ZoeBrewPalette.MutedText,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductMenuCard(product: Product, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isOrderable = !product.isSoldOut && !product.isPlaceholder
    ZoeBrewCard(modifier = modifier, onClick = onClick.takeIf { isOrderable }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ZoeBrewBeverageImage(
                imageUrl = product.imageUrl,
                blurHash = product.blurHash,
                artworkPaletteKey = product.artworkPaletteKey,
                contentDescription = product.imageAltText,
                modifier = Modifier.size(80.dp),
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(product.name, style = MaterialTheme.typography.titleMedium, color = ZoeBrewPalette.BotanicalText)
                Text(product.shortDescription, style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.MutedText)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = when {
                            product.isPlaceholder -> "—"
                            product.isSoldOut -> "Sold out"
                            else -> formatUsdCents(product.basePriceCents)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ZoeBrewPalette.DeepGreen
                    )
                    Text(product.badgeAttribute, style = MaterialTheme.typography.labelMedium, color = ZoeBrewPalette.MutedText)
                }
            }
        }
    }
}

// region Previews

private val previewState = ZoeBrewSeedCatalog.buildDefaultBundle().products.let { products ->
    MenuUiState(
        categories = products.map { it.categoryId }.distinct(),
        products = products,
        locationLabel = "Hayes Valley Beverage House · Counter Pickup",
        cartCount = 2,
        cartSubtotalCents = 1570,
        isLoading = false
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun MenuScreenPreview() {
    ZoeBrewTheme {
        MenuScreen(uiState = previewState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun MenuScreenNoMatchesPreview() {
    ZoeBrewTheme {
        MenuScreen(uiState = previewState.copy(products = emptyList(), cartCount = 0), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ProductMenuCardPreview() {
    ZoeBrewPreviewSurface {
        val product = previewState.products.first()
        ProductMenuCard(product, onClick = {})
        ProductMenuCard(product.copy(isSoldOut = true), onClick = {})
    }
}

// endregion
