package com.zoewave.probase.zoebrew.features.locations

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewCircleIconButton
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewIcons
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewOutlinedButton
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewPrimaryButton
import com.zoewave.probase.zoebrew.designsystem.components.iconForServiceMode
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.model.LocationFormatFilter
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocationsScreen(
    uiState: LocationsUiState,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onToggleMapView: () -> Unit = {},
    onSearchQueryChanged: (String) -> Unit = {},
    onFormatFilterSelected: (LocationFormatFilter) -> Unit = {},
    onSelectLocationClick: (ZoeBrewLocation) -> Unit = {},
    onConfirmCafeFulfillment: (ZoeBrewLocation, ServiceMode, String?) -> Unit = { _, _, _ -> },
    onScanTableQrClick: (ZoeBrewLocation) -> Unit = {},
    onDismissCafePicker: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ZoeBrewPalette.CreamBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZoeBrewCircleIconButton(
                icon = ZoeBrewIcons.ArrowBack,
                contentDescription = "Back",
                onClick = onBackClick
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Choose Location",
                style = MaterialTheme.typography.headlineSmall,
                color = ZoeBrewPalette.BotanicalText,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (uiState.isMapView) "List View" else "List View",
                style = MaterialTheme.typography.labelLarge,
                color = ZoeBrewPalette.CoastalTeal,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleMapView)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = ZoeBrewPalette.BorderSubtle)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LocationSearchPill(
                query = uiState.searchQuery,
                onQueryChanged = onSearchQueryChanged
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LocationFormatFilter.entries.forEach { filter ->
                    val selected = filter == uiState.selectedFilter
                    Surface(
                        onClick = { onFormatFilterSelected(filter) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) ZoeBrewPalette.PrimaryButtonGreen else ZoeBrewPalette.StoneSurface,
                        border = if (selected) null else BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else ZoeBrewPalette.BotanicalText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (uiState.isMapView) {
                AccessibleLocationMapCard(
                    locations = uiState.filteredLocations,
                    selectedLocationId = uiState.selectedLocationId,
                    onSelectLocation = onSelectLocationClick
                )
            }

            uiState.filteredLocations.forEach { location ->
                val isSelected = location.locationId == uiState.selectedLocationId
                LocationDetailCard(
                    location = location,
                    isSelected = isSelected,
                    activeMode = if (isSelected) uiState.selectedServiceMode else location.primaryFormat,
                    onSelectClick = { onSelectLocationClick(location) }
                )
            }
        }
    }

    val cafeLocation = uiState.cafeFulfillmentPickerLocation
    if (cafeLocation != null) {
        AlertDialog(
            onDismissRequest = onDismissCafePicker,
            title = {
                Text(
                    text = cafeLocation.displayName,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose your Flagship Café fulfillment method:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZoeBrewPalette.MutedText
                    )
                    ZoeBrewPrimaryButton(
                        text = "Order Ahead · Counter Pickup",
                        leadingIcon = ZoeBrewIcons.Cup,
                        onClick = {
                            onConfirmCafeFulfillment(cafeLocation, ServiceMode.CAFE_COUNTER_PICKUP, null)
                        }
                    )
                    ZoeBrewOutlinedButton(
                        text = "Order Ahead · Dine-In Ceramic Bar",
                        onClick = {
                            onConfirmCafeFulfillment(cafeLocation, ServiceMode.CAFE_DINE_IN, null)
                        }
                    )
                    ZoeBrewOutlinedButton(
                        text = "Scan Café Table QR",
                        leadingIcon = ZoeBrewIcons.QrCode,
                        onClick = {
                            onDismissCafePicker()
                            onScanTableQrClick(cafeLocation)
                        }
                    )
                    if (cafeLocation.validTableTokens.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                onConfirmCafeFulfillment(
                                    cafeLocation,
                                    ServiceMode.CAFE_TABLE_DELIVERY,
                                    cafeLocation.validTableTokens.first()
                                )
                            }
                        ) {
                            Text(
                                text = "Demo Verified Table Token (${cafeLocation.validTableTokens.first()})",
                                color = ZoeBrewPalette.CoastalTeal
                            )
                        }
                    }
                    if (uiState.tableTokenError != null) {
                        Text(
                            text = uiState.tableTokenError,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZoeBrewPalette.TerracottaAlert
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onDismissCafePicker) {
                    Text("Cancel", color = ZoeBrewPalette.MutedText)
                }
            }
        )
    }
}

@Composable
private fun LocationSearchPill(
    query: String,
    onQueryChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(26.dp),
        color = ZoeBrewPalette.CardWhite,
        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = ZoeBrewIcons.Search,
                contentDescription = "Search locations",
                tint = ZoeBrewPalette.MutedText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "City, postal code, or address...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZoeBrewPalette.MutedText
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChanged,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = ZoeBrewPalette.BotanicalText
                    ),
                    cursorBrush = SolidColor(ZoeBrewPalette.DeepGreen),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LocationDetailCard(
    location: ZoeBrewLocation,
    isSelected: Boolean,
    activeMode: ServiceMode,
    onSelectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val overlineText = if (isSelected) "SELECTED · ${location.statusOverline}" else location.statusOverline
    val overlineColor = when {
        isSelected -> ZoeBrewPalette.DeepGreenElevated
        location.primaryFormat == ServiceMode.WALK_UP_KIOSK -> ZoeBrewPalette.CoastalTeal
        location.primaryFormat.isCafeFormat -> ZoeBrewPalette.Copper
        else -> ZoeBrewPalette.DeepGreen
    }

    val primaryBadgeBg = if (location.primaryFormat.isCafeFormat) {
        ZoeBrewPalette.PeachBadge
    } else {
        ZoeBrewPalette.MintPill
    }
    val primaryBadgeText = if (location.primaryFormat.isCafeFormat) {
        ZoeBrewPalette.Copper
    } else {
        ZoeBrewPalette.MintPillText
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ZoeBrewPalette.CardWhite,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) ZoeBrewPalette.DeepGreen else ZoeBrewPalette.BorderSubtle
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = overlineText,
                    style = MaterialTheme.typography.labelSmall,
                    color = overlineColor
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) ZoeBrewPalette.SkyBlue else ZoeBrewPalette.StoneChip
                ) {
                    Text(
                        text = "~${location.estimatedPrepMinutes} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) ZoeBrewPalette.SkyBlueText else ZoeBrewPalette.BotanicalText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = location.displayName,
                style = MaterialTheme.typography.headlineSmall,
                color = ZoeBrewPalette.BotanicalText
            )

            Text(
                text = "${location.addressLine} · ${location.distanceLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = ZoeBrewPalette.MutedText
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = primaryBadgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = iconForServiceMode(activeMode),
                            contentDescription = null,
                            tint = primaryBadgeText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = activeMode.shortBadgeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryBadgeText
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZoeBrewPalette.StoneChip
                ) {
                    Text(
                        text = location.fulfillmentBadgeSecondary,
                        style = MaterialTheme.typography.labelMedium,
                        color = ZoeBrewPalette.MutedText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (location.stationInterruptionNotice != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZoeBrewPalette.WarmGold
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ZoeBrewIcons.InfoCircle,
                            contentDescription = null,
                            tint = ZoeBrewPalette.WarmGoldText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = location.stationInterruptionNotice ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = ZoeBrewPalette.WarmGoldText
                        )
                    }
                }
            } else if (isSelected) {
                Text(
                    text = location.activeMenuSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZoeBrewPalette.MutedText
                )
            }

            val buttonLabel = location.primaryFormat.actionButtonPrefix
            if (isSelected) {
                ZoeBrewPrimaryButton(
                    text = buttonLabel,
                    onClick = onSelectClick
                )
            } else {
                ZoeBrewOutlinedButton(
                    text = buttonLabel,
                    onClick = onSelectClick
                )
            }
        }
    }
}

@Composable
private fun AccessibleLocationMapCard(
    locations: List<ZoeBrewLocation>,
    selectedLocationId: String,
    onSelectLocation: (ZoeBrewLocation) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ZoeBrewPalette.StoneSurface,
        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "SAN FRANCISCO BAY · LIVE STATION MAP",
                style = MaterialTheme.typography.labelSmall,
                color = ZoeBrewPalette.CoastalTeal
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFE6EFEA))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        color = Color(0xFFC5D8CE),
                        start = Offset(0f, size.height * 0.35f),
                        end = Offset(size.width, size.height * 0.65f),
                        strokeWidth = 8.dp.toPx()
                    )
                    drawLine(
                        color = Color(0xFFC5D8CE),
                        start = Offset(size.width * 0.25f, 0f),
                        end = Offset(size.width * 0.62f, size.height),
                        strokeWidth = 6.dp.toPx()
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    locations.forEach { loc ->
                        val active = loc.locationId == selectedLocationId
                        Surface(
                            onClick = { onSelectLocation(loc) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) ZoeBrewPalette.DeepGreen else ZoeBrewPalette.CardWhite,
                            border = BorderStroke(1.dp, ZoeBrewPalette.DeepGreen)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = loc.shortSelectorName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else ZoeBrewPalette.DeepGreen
                                )
                                Text(
                                    text = "~${loc.estimatedPrepMinutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (active) ZoeBrewPalette.MintPill else ZoeBrewPalette.MutedText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 1020)
@Composable
private fun LocationsScreenPreview() {
    val bundle = ZoeBrewSeedCatalog.buildDefaultBundle()
    ZoeBrewTheme {
        LocationsScreen(
            uiState = LocationsUiState(
                filteredLocations = bundle.locations
            )
        )
    }
}
