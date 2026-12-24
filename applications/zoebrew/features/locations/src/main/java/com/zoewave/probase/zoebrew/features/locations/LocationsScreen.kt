package com.zoewave.probase.zoebrew.features.locations

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationsScreen(
    uiState: LocationsUiState,
    onBackClick: () -> Unit = {},
    onScanTableQrClick: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Select Location") },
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
                placeholder = { Text("Search by name or zip...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            )

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZoeBrewPalette.DeepGreen)
                }
            } else if (uiState.locations.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No locations found.", color = ZoeBrewPalette.MutedText)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(uiState.locations) { location ->
                        val isSelected = location.locationId == uiState.selectedLocationId
                        LocationDetailCard(
                            location = location,
                            isSelected = isSelected,
                            onSelectClick = { /* Set selected */ }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationDetailCard(
    location: ZoeBrewLocation,
    isSelected: Boolean,
    onSelectClick: () -> Unit
) {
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = location.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = ZoeBrewPalette.BotanicalText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = location.addressLine + ", " + location.city + " " + location.postalCode,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZoeBrewPalette.MutedText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = location.hoursLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZoeBrewPalette.WarmGoldText
                    )
                }
                Text(
                    text = location.distanceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ZoeBrewPalette.MutedText
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            ZoeBrewPrimaryButton(
                text = if (isSelected) "Selected" else "Order Here",
                onClick = onSelectClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

