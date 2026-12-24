package com.zoewave.probase.zoebrew.features.rewards

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardsScreen(
    uiState: RewardsUiState = RewardsUiState()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rewards") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ZoeBrewPalette.CreamBackground,
                    titleContentColor = ZoeBrewPalette.DeepGreen
                )
            )
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            if (uiState.isGuest) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Join ZoeBrew Rewards", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { /* launch sign-in */ }) {
                        Text("Sign In")
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Balance", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "${uiState.account?.pointsBalance ?: 0} pts",
                        style = MaterialTheme.typography.displayMedium,
                        color = ZoeBrewPalette.DeepGreen
                    )
                }
            }
        }
    }
}
