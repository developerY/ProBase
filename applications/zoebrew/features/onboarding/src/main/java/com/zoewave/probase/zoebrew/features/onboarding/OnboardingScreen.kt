package com.zoewave.probase.zoebrew.features.onboarding

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onContinueAsGuest: () -> Unit = {},
    onConfirmSignIn: () -> Unit = {},
    onFindLocationFirst: () -> Unit = {}
) {
    Box {
        Text("Onboarding Placeholder")
    }
}
