package com.zoewave.probase.ashbike.wear.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun WearSettingsRoute(
    viewModel: SettingsViewModel = hiltViewModel(),
    onNavigateToAbout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WearSettingsPage(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onNavigateToAbout = onNavigateToAbout
    )
}
