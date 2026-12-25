package com.zoewave.probase.zoebrew.features.locations

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.QrScanPurpose
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.zoewave.probase.zoebrew.model.LocationOperationalStatus
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation

@Composable
fun LocationsScreen(
    uiState: LocationsUiState,
    onEvent: (LocationsEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(title = "Select Location", onBackClick = { navTo(ZoeBrewRoute.Back) }) },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "search") {
                ZoeBrewTextField(
                    initialValue = uiState.searchQuery,
                    onValueChange = { onEvent(LocationsEvent.SearchChanged(it)) },
                    label = "Search by name, address or zip",
                    leadingIcon = { Icon(ZoeBrewIcons.Search, contentDescription = null, Modifier.size(18.dp)) }
                )
            }
            items(uiState.locations, key = { it.locationId }) { location ->
                LocationCard(
                    location = location,
                    activeMode = uiState.selectedServiceMode.takeIf { location.locationId == uiState.selectedLocationId },
                    onSelect = { onEvent(LocationsEvent.Select(location, it)) },
                    onScanTableQrClick = if (uiState.canScanTableCode) {
                        { navTo(ZoeBrewRoute.QrScanner(QrScanPurpose.CAFE_TABLE_TOKEN)) }
                    } else {
                        null
                    }
                )
            }
            if (uiState.locations.isEmpty()) {
                item(key = "empty") {
                    Text(
                        if (uiState.isLoading) "Loading locations…" else "No locations found.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ZoeBrewPalette.MutedText
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocationCard(
    location: ZoeBrewLocation,
    /** Mode in use when this is the current store, otherwise null. */
    activeMode: ServiceMode?,
    onSelect: (ServiceMode) -> Unit,
    /** Null hides the table-code option, for places where scanning isn't available. */
    onScanTableQrClick: (() -> Unit)?
) {
    // Table delivery needs a table code, so it is only reachable by scanning.
    val modes = location.supportedServiceModes - ServiceMode.CAFE_TABLE_DELIVERY
    var chosenMode by rememberSaveable(location.locationId, activeMode) {
        mutableStateOf(activeMode?.takeIf { it in modes } ?: location.primaryFormat)
    }
    val isOpen = location.operationalStatus != LocationOperationalStatus.CLOSED && !location.isPlaceholder
    val isCurrent = activeMode == chosenMode

    ZoeBrewCard(color = if (activeMode != null) ZoeBrewPalette.MintCardTint else ZoeBrewPalette.CardWhite) {
        Text(location.displayName, style = MaterialTheme.typography.titleMedium, color = ZoeBrewPalette.BotanicalText)
        Text(
            "${location.addressLine}, ${location.city} ${location.postalCode}",
            style = MaterialTheme.typography.bodyMedium,
            color = ZoeBrewPalette.MutedText
        )
        Text(location.hoursLabel, style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.WarmGoldText)
        location.stationInterruptionNotice?.let { ZoeBrewNotice(it, tone = NoticeTone.WARNING) }
        if (activeMode == ServiceMode.CAFE_TABLE_DELIVERY) ZoeBrewNotice("Delivering to your table.")
        if (modes.size > 1) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                modes.forEach { ZoeBrewSelectChip(it.displayLabel, it == chosenMode, { chosenMode = it }) }
            }
        }
        ZoeBrewPrimaryButton(
            text = when {
                !isOpen -> "Unavailable"
                isCurrent -> "Current Location"
                else -> "Order ${chosenMode.displayLabel} Here"
            },
            onClick = { onSelect(chosenMode) },
            enabled = isOpen
        )
        if (onScanTableQrClick != null && isOpen && location.validTableTokens.isNotEmpty()) {
            ZoeBrewOutlinedButton("Order to Your Table", onScanTableQrClick, leadingIcon = ZoeBrewIcons.QrCode)
        }
    }
}

// region Previews

private val previewState = ZoeBrewSeedCatalog.buildDefaultBundle().locations.let { locations ->
    LocationsUiState(
        locations = locations,
        isLoading = false,
        selectedLocationId = locations.first().locationId,
        selectedServiceMode = locations.first().primaryFormat
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LocationsScreenPreview() {
    ZoeBrewTheme {
        LocationsScreen(uiState = previewState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LocationsScreenNoResultsPreview() {
    ZoeBrewTheme {
        LocationsScreen(uiState = previewState.copy(locations = emptyList(), searchQuery = "Oslo"), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun LocationCardPreview() {
    ZoeBrewPreviewSurface {
        val location = previewState.locations.last()
        LocationCard(location, activeMode = location.primaryFormat, onSelect = {}, onScanTableQrClick = {})
        LocationCard(location, activeMode = null, onSelect = {}, onScanTableQrClick = null)
    }
}

// endregion
