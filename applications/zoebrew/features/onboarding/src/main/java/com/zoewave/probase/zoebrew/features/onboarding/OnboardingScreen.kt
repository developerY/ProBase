package com.zoewave.probase.zoebrew.features.onboarding

 
 
 

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewPreviewSurface
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewTextField
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewWordmark
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSignInSheet by rememberSaveable { mutableStateOf(false) }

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
                    .clickable(onClick = { onEvent(OnboardingEvent.ContinueAsGuest) })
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
            text = uiState.chosenLocationName?.let { "$it · Change" } ?: "Find a Location First",
            leadingIcon = ZoeBrewIcons.LocationPin,
            onClick = { navTo(ZoeBrewRoute.Locations) }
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
        SignInSheet(
            uiState = uiState,
            onEvent = onEvent,
            navTo = { showSignInSheet = false }
        )
    }
}

/** Closes itself by navigating [ZoeBrewRoute.Back]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInSheet(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    ModalBottomSheet(
        onDismissRequest = { navTo(ZoeBrewRoute.Back) },
        modifier = modifier,
        containerColor = ZoeBrewPalette.CreamBackground
    ) {
        SignInForm(uiState, onEvent, navTo)
    }
}

@Composable
private fun SignInForm(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp).padding(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Join ZoeBrew Rewards",
            style = MaterialTheme.typography.headlineSmall,
            color = ZoeBrewPalette.DeepGreen
        )
        Text(
            text = "Earn points on your orders. Your details stay on this phone for now.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZoeBrewPalette.MutedText
        )
        ZoeBrewTextField(uiState.name, { onEvent(OnboardingEvent.NameChanged(it)) }, "Full Name", error = uiState.nameError)
        ZoeBrewTextField(uiState.email, { onEvent(OnboardingEvent.EmailChanged(it)) }, "Email", error = uiState.emailError)
        ZoeBrewPrimaryButton(
            text = "Continue",
            enabled = uiState.canSubmit,
            onClick = {
                onEvent(OnboardingEvent.SignIn)
                navTo(ZoeBrewRoute.Back)
            }
        )
    }
}

// region Previews

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingScreenPreview() {
    ZoeBrewTheme {
        OnboardingScreen(uiState = OnboardingUiState(), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingScreenLocationChosenPreview() {
    ZoeBrewTheme {
        OnboardingScreen(uiState = OnboardingUiState(chosenLocationName = "Hayes Valley Beverage House"), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SignInSheetPreview() {
    ZoeBrewTheme {
        SignInSheet(uiState = OnboardingUiState(), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun SignInFormPreview() {
    ZoeBrewPreviewSurface {
        SignInForm(uiState = OnboardingUiState(name = "Ada Byron", email = "ada@", emailError = "Invalid email address"), onEvent = {}, navTo = {})
    }
}

// endregion
