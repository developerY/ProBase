package com.zoewave.probase.zoebrew.features.cart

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
import com.zoewave.probase.zoebrew.model.CartItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    uiState: CartCheckoutUiState = CartCheckoutUiState(),
    onBackClick: () -> Unit = {},
    onCheckoutClick: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Your Cart") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(ZoeBrewIcons.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ZoeBrewPalette.CreamBackground,
                    titleContentColor = ZoeBrewPalette.DeepGreen,
                    navigationIconContentColor = ZoeBrewPalette.DeepGreen
                )
            )
        },
        bottomBar = {
            if (uiState.cartQuote?.items?.isNotEmpty() == true) {
                Surface(
                    color = ZoeBrewPalette.CreamBackground,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        ZoeBrewPrimaryButton(
                            text = "Checkout - \$$((uiState.cartQuote.totalCents) / 100.0)",
                            onClick = onCheckoutClick,
                            enabled = uiState.canCheckout,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { paddingValues ->
        val items = uiState.cartQuote?.items ?: emptyList()
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Your cart is empty.", color = ZoeBrewPalette.MutedText)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(items) { item ->
                    CartItemCard(item = item)
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Subtotal: \$$((uiState.cartQuote?.subtotalCents ?: 0) / 100.0)",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Estimated Tax: \$$((uiState.cartQuote?.estimatedTaxCents ?: 0) / 100.0)",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(item: CartItem) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ZoeBrewPalette.StoneSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZoeBrewBeverageImage(
                imageUrl = item.imageUrl,
                blurHash = item.blurHash,
                artworkPaletteKey = item.artworkPaletteKey,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                cornerRadius = 8.dp
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZoeBrewPalette.BotanicalText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.customizationSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoeBrewPalette.MutedText
                )
            }
            Text(
                text = "\$${item.unitPriceCents / 100.0} x${item.quantity}",
                style = MaterialTheme.typography.titleMedium,
                color = ZoeBrewPalette.DeepGreen
            )
        }
    }
}
