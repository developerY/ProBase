package com.zoewave.probase.zoebrew.features.menu

import androidx.compose.foundation.clickable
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
import com.zoewave.probase.zoebrew.model.Product

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    uiState: MenuUiState = MenuUiState(),
    onProductClick: (String) -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Menu") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ZoeBrewPalette.CreamBackground,
                    titleContentColor = ZoeBrewPalette.DeepGreen
                )
            )
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { /* update search */ },
                placeholder = { Text("Search drinks...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(uiState.products) { product ->
                    ProductMenuCard(product, onProductClick)
                }
            }
        }
    }
}

@Composable
fun ProductMenuCard(product: Product, onProductClick: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ZoeBrewPalette.StoneSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .clickable { onProductClick(product.productId) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZoeBrewBeverageImage(
                imageUrl = product.imageUrl,
                blurHash = product.blurHash,
                artworkPaletteKey = product.artworkPaletteKey,
                contentDescription = product.imageAltText,
                modifier = Modifier.size(80.dp),
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZoeBrewPalette.BotanicalText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = product.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoeBrewPalette.MutedText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "\$${product.basePriceCents / 100.0}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZoeBrewPalette.WarmGoldText
                )
            }
        }
    }
}
