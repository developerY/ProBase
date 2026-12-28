package com.zoewave.probase.ashbike.wear.features.rides.ui.maps

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Text
import com.zoewave.ashbike.model.bike.LocationPoint
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.wear.features.rides.RidesViewModel
import com.zoewave.probase.ashbike.wear.features.rides.RouteUiState
import com.zoewave.probase.ashbike.wear.features.rides.ui.graphs.ElevationProfileScreen
import com.zoewave.ashbike.wear.rides.R.string as RidesR

@Composable
fun WearRideMapRoute(rideId: String, viewModel: RidesViewModel = hiltViewModel()) {
    RouteScreen(rideId, viewModel) { points, units ->
        val plot = remember(points) { RoutePlot.from(points) }
        if (plot == null) Message(RidesR.applications_ashbike_apps_wear_features_rides_no_gps_data)
        else WearRideMapScreen(plot, units)
    }
}

@Composable
fun ElevationRoute(rideId: String, viewModel: RidesViewModel = hiltViewModel()) {
    RouteScreen(rideId, viewModel) { points, units -> ElevationProfileScreen(points, units) }
}

@Composable
private fun RouteScreen(
    rideId: String,
    viewModel: RidesViewModel,
    content: @Composable (List<LocationPoint>, UnitSystem) -> Unit
) {
    val route by remember(rideId) { viewModel.getRoute(rideId) }
        .collectAsStateWithLifecycle(initialValue = RouteUiState.Loading)
    val units by viewModel.units.collectAsStateWithLifecycle()

    when (val state = route) {
        RouteUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        RouteUiState.NotFound -> Message(RidesR.applications_ashbike_apps_wear_features_rides_ride_not_found)
        is RouteUiState.Loaded -> content(state.points, units)
    }
}

@Composable
private fun Message(text: Int) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text = stringResource(text), textAlign = TextAlign.Center)
    }
}
