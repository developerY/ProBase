package com.zoewave.probase.zoebrew.features.locations

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun LocationsScreen(
    uiState: LocationsUiState,
    onBackClick: () -> Unit = {},
    onScanTableQrClick: () -> Unit = {}
) {
    Box {
        Text("Locations Placeholder")
    }
}
