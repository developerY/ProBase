package com.zoewave.probase.zoebrew.features.onboarding

 
 
 

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewBeverageImage
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewIcons
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewOutlinedButton
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewPrimaryButton
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewWordmark
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onNameChange: (String) -> Unit = {},
    onEmailChange: (String) -> Unit = {},
    onContinueAsGuest: () -> Unit = {},
    onConfirmSignIn: () -> Unit = {},
    onFindLocationFirst: () -> Unit = {}
) {
    var showSignInSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZoeBrewPalette.CreamBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZoeBrewWordmark()
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onContinueAsGuest)
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Continue as Guest",
                    style = MaterialTheme.typography.titleSmall,
                    color = ZoeBrewPalette.MutedText
                )
            }
        }

        ZoeBrewBeverageImage(
            imageUrl = "",
            blurHash = "",
            artworkPaletteKey = "seasonal_blossom",
            contentDescription = "ZoeBrew signature non-alcoholic beverages",
            modifier = Modifier
                .fillMaxWidth()
                .height(225.dp),
            cornerRadius = 22.dp
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ZoeBrewPalette.MintPill
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = ZoeBrewIcons.BotanicalLeaf,
                    contentDescription = null,
                    tint = ZoeBrewPalette.MintPillText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "One App · Every ZoeBrew Experience",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZoeBrewPalette.MintPillText
                )
            }
        }

        Text(
            text = "Brewing Life.\nOrdered Your Way.",
            style = MaterialTheme.typography.displaySmall,
            color = ZoeBrewPalette.DeepGreen
        )

        Text(
            text = "Discover a nearby location, customize every sip, pay ahead, and pick up seamlessly.",
            style = MaterialTheme.typography.bodyLarge,
            color = ZoeBrewPalette.MutedText
        )

        Spacer(modifier = Modifier.height(4.dp))

        ZoeBrewPrimaryButton(
            text = "Create Account or Sign In",
            onClick = { showSignInSheet = true }
        )

        ZoeBrewOutlinedButton(
            text = "Find a Location First",
            leadingIcon = ZoeBrewIcons.LocationPin,
            onClick = onFindLocationFirst
        )

        Text(
            text = "100% Non-Alcoholic Modern Beverage House · ZoeBrew Rewards",
            style = MaterialTheme.typography.bodySmall,
            color = ZoeBrewPalette.MutedText,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 12.dp)
        )
    }

    if (showSignInSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSignInSheet = false },
            containerColor = ZoeBrewPalette.CreamBackground
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Sign In to ZoeBrew Rewards",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ZoeBrewPalette.DeepGreen
                )
                Text(
                    text = "Sync your Botanical Member rewards, favorite drink customizations, and pickup receipts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZoeBrewPalette.MutedText
                )

                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = onNameChange,
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let { { Text(it) } },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.email,
                    onValueChange = onEmailChange,
                    isError = uiState.emailError != null,
                    supportingText = uiState.emailError?.let { { Text(it) } },
                    label = { Text("Verified Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                ZoeBrewPrimaryButton(
                    text = "Continue",
                    enabled = uiState.canSubmit,
                    onClick = {
                        showSignInSheet = false
                        onConfirmSignIn()
                    }
                )
            }
        }
    }
}
