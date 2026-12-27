package com.zoewave.ashbike.mobile.home.components

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.zoewave.ashbike.mobile.home.components.dials.SlidableGoogleMap
import com.zoewave.ashbike.mobile.home.components.dials.StatsSection
import com.zoewave.ashbike.mobile.home.components.dials.StatsSectionType
import com.zoewave.ashbike.mobile.home.components.main.SpeedAndProgressCard
import com.zoewave.ashbike.mobile.home.components.main.StatsRow
import com.zoewave.ashbike.mobile.home.ui.HomeEvent
import com.zoewave.ashbike.mobile.home.ui.HomeUiState
import com.zoewave.ashbike.model.bike.RideState
import com.zoewave.probase.ashbike.features.main.navigation.AshBikeDestination
import com.zoewave.probase.core.model.yelp.BusinessInfo

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@Composable
fun BikeDashboardContent(
    modifier: Modifier = Modifier,
    uiState: HomeUiState.Success,
    onHomeEvent: (HomeEvent) -> Unit,
    navTo: (AshBikeDestination) -> Unit,
    coffeeShops: List<BusinessInfo>, // Added parameter
    placeName: String?, // Added parameter
    onFindCafes: () -> Unit // Added parameter
) {

    var isMapPanelVisible by rememberSaveable { mutableStateOf(false) }
    val bikeRideInfo = uiState.bikeData
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    bikeRideInfo.isBikeConnected
    bikeRideInfo.batteryLevel
    val rideState = bikeRideInfo.rideState
    val currRiding = rideState == RideState.Riding

    val containerColor =
        if (currRiding) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val contentColor =
        if (currRiding) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = modifier.fillMaxSize()) { // Wrap content in a Box
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SpeedAndProgressCard(
                uiState = uiState,
                onHomeEvent = onHomeEvent,
                navTo = navTo,
                containerColor = containerColor,
                contentColor = contentColor,
                onShowMapPanel = { isMapPanelVisible = true } // Pass callback to show map
            )

            StatsRow(
                uiState = uiState,
            )

            StatsSection(
                uiState = uiState,
                sectionType = StatsSectionType.HEALTH,
                onEvent = onHomeEvent
            )
        }

        // Slidable Google Map Panel, aligned to the bottom of the Box
        // Must be a live Flow
        AnimatedVisibility(
            visible = isMapPanelVisible,
            modifier = Modifier.align(Alignment.BottomCenter), // Ensures it's at the bottom of the Box
            enter = slideInVertically(initialOffsetY = { fullHeight -> fullHeight }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { fullHeight -> fullHeight }) + fadeOut()
        ) {
            SlidableGoogleMap(
                uiState = uiState,
                onClose = { isMapPanelVisible = false },
                showMapContent = false, // Set to false to show green screen fallback
                coffeeShops = coffeeShops, // Passed parameter
                placeName = placeName, // Passed parameter
                onFindCafes = onFindCafes // Passed parameter
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun BikeDashboardContentPreview() {
    BikeDashboardContent(
        uiState = HomeUiState.Success(
            bikeData = com.zoewave.ashbike.model.bike.BikeRideInfo(
                location = null, currentSpeed = 0.0, averageSpeed = 0.0, maxSpeed = 0.0,
                currentTripDistance = 0f, totalTripDistance = null, remainingDistance = null,
                elevationGain = 0.0, elevationLoss = 0.0, caloriesBurned = 0,
                rideDuration = "00:00", settings = kotlinx.collections.immutable.persistentMapOf(), heading = 0f,
                elevation = 0.0, isBikeConnected = false, batteryLevel = null, motorPower = null,
                rideState = RideState.NotStarted, bikeWeatherInfo = null, heartbeat = null,
                gpsUpdateIntervalMillis = 0L, ridePath = emptyList()
            )
        ),
        onHomeEvent = {},
        navTo = {},
        coffeeShops = emptyList(),
        placeName = null,
        onFindCafes = {}
    )
}
