package com.zoewave.probase.zoebrew.features.cart

import androidx.compose.runtime.Composable

@Composable
fun CartCheckoutScreen(
    uiState: CartCheckoutUiState = CartCheckoutUiState(),
    onBackClick: () -> Unit = {},
    onCheckoutClick: () -> Unit = {}
) {
    CartScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onCheckoutClick = onCheckoutClick
    )
}
