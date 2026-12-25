package com.zoewave.probase.zoebrew.features.account

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/** Placeholder text describing what the app does today. Needs approved legal copy before release (ZB-D-06). */
private val DraftSections = listOf(
    "Terms" to "Ordering in this version is a demonstration. No payment is taken and no store receives your order.",
    "Rewards Terms" to "Points are for demonstration, are kept on this phone, and have no cash value.",
    "Privacy" to "Your name, email, orders, favorites and preferences are stored on this phone. The app connects to the " +
        "internet to download the menu and images.",
    "Deleting Your Data" to "Use \"Delete my data\" on the Account screen, or uninstall the app, to remove everything it stored.",
    "Allergens" to "Everything is prepared on shared equipment. Nutrition and allergen details are estimates. If you have a " +
        "severe allergy, contact the location before ordering.",
    "Non-Alcoholic" to "All ZoeBrew drinks are described as non-alcoholic. Kombucha is fermented and can contain trace alcohol."
)

data class LegalUiState(val sections: List<Pair<String, String>> = DraftSections)

/** Read-only, so it has no events. */
@Composable
fun LegalScreen(
    uiState: LegalUiState,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(title = "Terms & Privacy", onBackClick = { navTo(ZoeBrewRoute.Back) }) },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ZoeBrewNotice("Draft. These texts have not been legally reviewed.", tone = NoticeTone.WARNING)
            uiState.sections.forEach { (title, body) ->
                ZoeBrewCard {
                    ZoeBrewSectionTitle(title)
                    Text(body, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

// region Previews

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LegalScreenPreview() {
    ZoeBrewTheme {
        LegalScreen(uiState = LegalUiState(), navTo = {})
    }
}

// endregion
