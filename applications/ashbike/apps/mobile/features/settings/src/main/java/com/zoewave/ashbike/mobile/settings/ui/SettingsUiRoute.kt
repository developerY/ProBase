package com.zoewave.ashbike.mobile.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.zoewave.probase.core.ui.components.status.ErrorScreen
import com.zoewave.probase.core.ui.components.status.LoadingScreen

internal const val ROUTE_NAME =
    "settings_ui_route" // Assuming this was intended to be here or is defined elsewhere for navigation
internal const val ARG_CARD_TO_EXPAND = "cardToExpandArg" // Added argument name

@Composable
fun SettingsUiRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    initialCardKeyToExpand: String? // Added parameter
) {
    val uiState = viewModel.uiState.collectAsState().value
    // val showGpsCountdown by viewModel.showGpsCountdown.collectAsState() // Collect the new state

    when (val state = uiState) {
        is SettingsUiState.Loading -> {
            LoadingScreen()
        }

        is SettingsUiState.Error -> {
            ErrorScreen(errorMessage = state.message)
        }

        is SettingsUiState.Success -> {
            SettingsScreenEx(
                modifier = modifier,
                uiState = state,
                onEvent = viewModel::onEvent,
                initialCardKeyToExpand = initialCardKeyToExpand // Passed to SettingsScreenEx
            )
        }
    }
}
