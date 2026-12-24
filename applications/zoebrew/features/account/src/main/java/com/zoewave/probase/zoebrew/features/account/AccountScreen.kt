package com.zoewave.probase.zoebrew.features.account

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    uiState: AccountUiState = AccountUiState()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Account") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ZoeBrewPalette.CreamBackground,
                    titleContentColor = ZoeBrewPalette.DeepGreen
                )
            )
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val session = uiState.session
            if (session == null || session.isGuest) {
                Text("Guest Account", style = MaterialTheme.typography.titleLarge)
            } else {
                Text(session.displayName, style = MaterialTheme.typography.titleLarge)
                Text(session.email, style = MaterialTheme.typography.bodyMedium, color = ZoeBrewPalette.MutedText)
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(onClick = { /* TODO sign out / delete account */ }) {
                Text("Account Settings")
            }
        }
    }
}
