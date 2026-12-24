package com.zoewave.probase.zoebrew.features.onboarding

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewBeverageImage
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewIcons
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewOutlinedButton
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewPrimaryButton
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewWordmark
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    modifier: Modifier = Modifier,
    onContinueAsGuest: () -> Unit = {},
    onOpenSignIn: () -> Unit = {},
    onDismissSignIn: () -> Unit = {},
    onNameChange: (String) -> Unit = {},
    onEmailChange: (String) -> Unit = {},
    onConfirmSignIn: () -> Unit = {},
    onFindLocationFirst: () -> Unit = {}
) {
    Column(
        modifier = modifier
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
            imageUrl = uiState.heroImageUrl,
            blurHash = uiState.heroBlurHash,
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
            text = "Discover a nearby location, customize every sip, pay ahead, and pick up seamlessly—whether you visit a walk-up kiosk, 24/7 drive-through, or flagship café.",
            style = MaterialTheme.typography.bodyLarge,
            color = ZoeBrewPalette.MutedText
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            uiState.highlights.forEach { item ->
                OnboardingHighlightCard(highlight = item)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        ZoeBrewPrimaryButton(
            text = "Create Account or Sign In",
            onClick = onOpenSignIn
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

    if (uiState.showSignInSheet) {
        AlertDialog(
            onDismissRequest = onDismissSignIn,
            title = {
                Text(
                    text = "Sign In to ZoeBrew Rewards",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Sync your Botanical Member rewards, favorite drink customizations, and pickup receipts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZoeBrewPalette.MutedText
                    )
                    OutlinedTextField(
                        value = uiState.memberNameInput,
                        onValueChange = onNameChange,
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = uiState.memberEmailInput,
                        onValueChange = onEmailChange,
                        label = { Text("Verified Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmSignIn) {
                    Text(
                        text = "Continue",
                        fontWeight = FontWeight.Bold,
                        color = ZoeBrewPalette.DeepGreen
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSignIn) {
                    Text("Cancel", color = ZoeBrewPalette.MutedText)
                }
            }
        )
    }
}

@Composable
private fun OnboardingHighlightCard(
    highlight: OnboardingFeatureHighlight,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ZoeBrewPalette.StoneSurface,
        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (highlight.isDriveThrough) ZoeBrewPalette.SkyBlue
                        else ZoeBrewPalette.MintPill
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (highlight.isDriveThrough) ZoeBrewIcons.Car else ZoeBrewIcons.Storefront,
                    contentDescription = null,
                    tint = if (highlight.isDriveThrough) ZoeBrewPalette.SkyBlueText else ZoeBrewPalette.MintPillText,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = highlight.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZoeBrewPalette.BotanicalText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = highlight.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZoeBrewPalette.MutedText
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 920)
@Composable
private fun OnboardingScreenPreview() {
    ZoeBrewTheme {
        OnboardingScreen(uiState = OnboardingUiState())
    }
}
