package com.zoewave.probase.seacatz.mobile

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zoewave.probase.seacatz.mobile.ui.components.SeaCatzBottomNavBar
import com.zoewave.probase.seacatz.mobile.ui.components.SeaCatzDestination
import com.zoewave.probase.seacatz.mobile.ui.components.SeaCatzTopHeader
import com.zoewave.probase.seacatz.mobile.ui.screens.AddUserPinDialog
import com.zoewave.probase.seacatz.mobile.ui.screens.BrainScreen
import com.zoewave.probase.seacatz.mobile.ui.screens.ForecastScreen
import com.zoewave.probase.seacatz.mobile.ui.screens.HomeDashboardScreen
import com.zoewave.probase.seacatz.mobile.ui.screens.LocationPickerBottomSheet
import com.zoewave.probase.seacatz.mobile.ui.screens.OceanMapScreen
import com.zoewave.probase.seacatz.mobile.ui.screens.OnboardingScreen
import com.zoewave.probase.seacatz.mobile.ui.screens.SafetyScreen
import com.zoewave.probase.seacatz.mobile.ui.screens.SettingsBottomSheet
import com.zoewave.probase.seacatz.mobile.ui.state.SeaCatzViewModel
import com.zoewave.probase.seacatz.mobile.ui.theme.SeaCatzTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SeaCatzRootApp()
        }
    }
}

@Composable
fun SeaCatzRootApp(
    viewModel: SeaCatzViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showLocationPicker by remember { mutableStateOf(false) }
    var showAddPinDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        coroutineScope.launch {
            if (granted) {
                snackbarHostState.showSnackbar("Foreground location permitted. Centered on nearest coastal spot.")
                viewModel.selectLocation("santa-barbara-leadbetter")
            } else {
                snackbarHostState.showSnackbar("Location permission declined — manual coastal search remains fully available.")
            }
        }
    }

    LaunchedEffect(state.statusBannerMessage) {
        val msg = state.statusBannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissStatusBanner()
        }
    }

    SeaCatzTheme(themeMode = state.preferences.themeMode) {
        if (!state.preferences.onboardingCompleted && state.locations.isNotEmpty()) {
            OnboardingScreen(
                locations = state.locations,
                onComplete = { locId, activity, units ->
                    viewModel.completeOnboarding(locId, activity, units)
                },
            )
            return@SeaCatzTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: SeaCatzDestination.HOME.route
        val currentDest = SeaCatzDestination.entries.firstOrNull { it.route == currentRoute }
            ?: SeaCatzDestination.HOME

        fun navigateTo(dest: SeaCatzDestination) {
            navController.navigate(dest.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val hasActiveWarning = state.brainReport?.activeWarnings?.isNotEmpty() == true

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SeaCatzTopHeader(
                        location = state.activeLocation,
                        snapshot = state.snapshot,
                        nowEpochMs = state.nowEpochMs,
                        isRefreshing = state.isRefreshing,
                        onLocationClick = { showLocationPicker = true },
                        onToggleFavorite = viewModel::toggleFavoriteActiveLocation,
                        onRefresh = viewModel::refreshActiveLocation,
                        onOpenSettings = { showSettingsSheet = true },
                    )
                }
            },
            bottomBar = {
                SeaCatzBottomNavBar(
                    currentDestination = currentDest,
                    hasActiveWarning = hasActiveWarning,
                    onNavigate = ::navigateTo,
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                NavHost(
                    navController = navController,
                    startDestination = SeaCatzDestination.HOME.route,
                ) {
                    composable(SeaCatzDestination.HOME.route) {
                        HomeDashboardScreen(
                            state = state,
                            onSelectActivity = viewModel::selectActivity,
                            onNavigateBrain = { navigateTo(SeaCatzDestination.BRAIN) },
                            onNavigateForecast = { navigateTo(SeaCatzDestination.FORECAST) },
                            onNavigateSafety = { navigateTo(SeaCatzDestination.SAFETY) },
                        )
                    }
                    composable(SeaCatzDestination.MAP.route) {
                        OceanMapScreen(
                            state = state,
                            onInspectSpot = viewModel::inspectMapSpot,
                            onSelectSpotAndNavigateForecast = { spotId ->
                                viewModel.selectLocation(spotId)
                                navigateTo(SeaCatzDestination.FORECAST)
                            },
                            onSelectSpotAndNavigateBrain = { spotId ->
                                viewModel.selectLocation(spotId)
                                navigateTo(SeaCatzDestination.BRAIN)
                            },
                            onOpenAddPinDialog = { showAddPinDialog = true },
                            onRequestLocationPermission = {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                        )
                    }
                    composable(SeaCatzDestination.FORECAST.route) {
                        ForecastScreen(
                            state = state,
                            onSelectHorizon = viewModel::selectHorizon,
                            onNavigateSafety = { navigateTo(SeaCatzDestination.SAFETY) },
                        )
                    }
                    composable(SeaCatzDestination.BRAIN.route) {
                        BrainScreen(
                            state = state,
                            onNavigateSafety = { navigateTo(SeaCatzDestination.SAFETY) },
                        )
                    }
                    composable(SeaCatzDestination.SAFETY.route) {
                        SafetyScreen(
                            state = state,
                            onToggleChecklistItem = viewModel::toggleChecklistItem,
                            onSaveTripPlan = viewModel::saveTripPlan,
                            onClearTripPlan = viewModel::clearTripPlan,
                        )
                    }
                }
            }
        }

        if (showLocationPicker) {
            LocationPickerBottomSheet(
                locations = state.locations,
                activeLocationId = state.activeLocation?.id,
                onSelectLocation = viewModel::selectLocation,
                onToggleFavorite = viewModel::toggleFavorite,
                onDeleteUserPin = viewModel::deleteUserPin,
                onOpenAddPin = { showAddPinDialog = true },
                onDismiss = { showLocationPicker = false },
            )
        }

        if (showAddPinDialog) {
            AddUserPinDialog(
                onSave = viewModel::saveUserPin,
                onDismiss = { showAddPinDialog = false },
            )
        }

        if (showSettingsSheet) {
            SettingsBottomSheet(
                preferences = state.preferences,
                onUpdateUnitSystem = viewModel::updateUnitSystem,
                onUpdateThemeMode = viewModel::updateThemeMode,
                onClearCache = viewModel::clearCache,
                onDismiss = { showSettingsSheet = false },
            )
        }
    }
}
