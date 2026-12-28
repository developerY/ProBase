package com.zoewave.probase.ashbike.wear.ui.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.wear.compose.foundation.pager.PagerState
import com.zoewave.probase.ashbike.wear.features.rides.ui.detail.RideDetailRoute
import com.zoewave.probase.ashbike.wear.features.rides.ui.graphs.WeeklyDistanceRoute
import com.zoewave.probase.ashbike.wear.features.rides.ui.maps.ElevationRoute
import com.zoewave.probase.ashbike.wear.features.rides.ui.maps.WearRideMapRoute
import com.zoewave.probase.ashbike.wear.features.rides.ui.weather.WeatherRoute
import com.zoewave.probase.ashbike.wear.features.settings.ui.AboutScreen
import com.zoewave.probase.ashbike.wear.ui.navigation.AshBikeRoute.Core
import com.zoewave.probase.ashbike.wear.ui.navigation.AshBikeRoute.Info

/** @param navigateToRide closes every screen above the speedometer. */
fun ashBikeWearNavEntryProvider(
    key: AshBikeRoute,
    pagerState: PagerState,
    navigateTo: (AshBikeRoute) -> Unit,
    navigateBack: () -> Unit,
    navigateToRide: () -> Unit
): NavEntry<AshBikeRoute> = NavEntry(key) {
    when (key) {
        Core.HomePager -> AshBikeWearPager(
            pagerState = pagerState,
            onNavigateToRideDetail = { navigateTo(Core.RideDetail(it)) },
            onNavigateToWeekly = { navigateTo(Info.WeeklyDistance) },
            onNavigateToWeather = { navigateTo(Info.Weather) },
            onNavigateToAbout = { navigateTo(Info.About) }
        )
        is Core.RideDetail -> RideDetailRoute(
            rideId = key.rideId,
            onWearRideMapRoute = { navigateTo(Core.RideMap(it)) },
            onElevationClick = { navigateTo(Core.Elevation(it)) },
            onNavigateBack = navigateBack
        )
        is Core.RideMap -> WearRideMapRoute(rideId = key.rideId)
        is Core.Elevation -> ElevationRoute(rideId = key.rideId)
        Info.Weather -> WeatherRoute(onRideStarted = navigateToRide)
        Info.WeeklyDistance -> WeeklyDistanceRoute()
        Info.About -> AboutScreen()
    }
}
