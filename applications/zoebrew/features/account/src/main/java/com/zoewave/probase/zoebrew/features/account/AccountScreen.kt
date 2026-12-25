package com.zoewave.probase.zoebrew.features.account

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.model.FavoriteDrinkPreset
import com.zoewave.probase.zoebrew.model.CustomerSession
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.zoewave.probase.zoebrew.model.DietaryPreferenceTag
import com.zoewave.probase.zoebrew.model.NotificationPreferences

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountScreen(
    uiState: AccountUiState,
    onEvent: (AccountEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    val session = uiState.session
    Scaffold(
        modifier = modifier,
        topBar = {
            ZoeBrewTopBar(title = "Account") {
                if (session?.isGuest == false) ZoeBrewTextLink("Sign Out", { onEvent(AccountEvent.SignOut) })
            }
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        if (session == null) {
            ZoeBrewEmptyState("Loading your account…", Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ZoeBrewCard(color = ZoeBrewPalette.StoneSurface) {
                if (session.isGuest) {
                    Text("Guest", style = MaterialTheme.typography.titleLarge)
                    Text("Sign in to earn rewards on your orders.", style = MaterialTheme.typography.bodyMedium)
                    ZoeBrewMintPillButton("Sign In or Join", { navTo(ZoeBrewRoute.SignIn) })
                } else {
                    Text(session.displayName, style = MaterialTheme.typography.titleLarge)
                    Text(session.email, style = MaterialTheme.typography.bodyMedium, color = ZoeBrewPalette.MutedText)
                }
            }

            ZoeBrewCard {
                ZoeBrewSectionTitle("Favorite Drinks")
                if (uiState.favorites.isEmpty()) {
                    Text("Tap the heart on a drink to save it here.", style = MaterialTheme.typography.bodyMedium, color = ZoeBrewPalette.MutedText)
                }
                uiState.favorites.forEach { favorite ->
                    LinkRow(favorite.productName, favorite.customizationSummary) {
                        navTo(ZoeBrewRoute.CustomizeDrink(favorite.productId, useFavorite = true))
                    }
                }
            }

            ZoeBrewCard {
                ZoeBrewSectionTitle("Dietary Preferences")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DietaryPreferenceTag.entries.forEach { tag ->
                        ZoeBrewSelectChip(tag.displayLabel, tag in uiState.dietaryPreferences, { onEvent(AccountEvent.ToggleDietaryPreference(tag)) })
                    }
                }
                Text(
                    "Saved for you. They don't change the menu yet, and never guarantee allergen-free preparation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoeBrewPalette.MutedText
                )
            }

            NotificationsCard(uiState.notifications) { onEvent(AccountEvent.UpdateNotifications(it)) }

            ZoeBrewCard {
                LinkRow("ZoeBrew Academy", onClick = { navTo(ZoeBrewRoute.Academy()) })
                LinkRow("Help & Order Support", onClick = { navTo(ZoeBrewRoute.Support()) })
                LinkRow("Terms, Privacy & Allergens", onClick = { navTo(ZoeBrewRoute.Legal) })
            }
            ZoeBrewTextLink("Delete my data", { showDeleteDialog = true })
        }
    }
    if (showDeleteDialog) {
        DeleteDialog(onDismiss = { showDeleteDialog = false }, onConfirm = { showDeleteDialog = false; onEvent(AccountEvent.DeleteData(it)) })
    }
}

@Composable
private fun NotificationsCard(current: NotificationPreferences, onChange: (NotificationPreferences) -> Unit) {
    ZoeBrewCard {
        ZoeBrewSectionTitle("Notifications")
        Text("Notifications aren't available yet. We'll use these choices when they are.", style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.MutedText)
        SwitchRow("Order updates", current.essentialOrderUpdates) { onChange(current.copy(essentialOrderUpdates = it)) }
        SwitchRow("Arrival and pickup reminders", current.arrivalAndPickupReminders) { onChange(current.copy(arrivalAndPickupReminders = it)) }
        SwitchRow("Offers and news", current.promotionalOffersOptIn) { onChange(current.copy(promotionalOffersOptIn = it)) }
        SwitchRow("Quiet hours (${current.quietHoursWindow})", current.quietHoursEnabled) { onChange(current.copy(quietHoursEnabled = it)) }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun DeleteDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete your data?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("This removes your profile, orders, points, favorites and support requests from this phone. It can't be undone.")
                ZoeBrewTextField(typed, { typed = it }, "Type ${AccountViewModel.DELETE_CONFIRMATION} to confirm")
            }
        },
        confirmButton = {
            ZoeBrewTextLink("Delete", { onConfirm(typed.trim()) }, enabled = typed.trim() == AccountViewModel.DELETE_CONFIRMATION)
        },
        dismissButton = { ZoeBrewTextLink("Cancel", onDismiss) }
    )
}

// region Previews

private val previewMemberState = AccountUiState(
    session = CustomerSession(
        isGuest = false,
        customerId = "preview",
        displayName = "Ada Byron",
        firstName = "Ada",
        initials = "AB",
        email = "ada@example.com",
        hasCompletedOnboarding = true
    ),
    favorites = listOf(
        FavoriteDrinkPreset("f1", "p1", "Golden Hour Vanilla Oat Latte", "16 oz · Iced · Oat Milk", emptyMap(), 595)
    ),
    dietaryPreferences = setOf(DietaryPreferenceTag.VEGAN_HIGHLIGHT)
)

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun AccountScreenMemberPreview() {
    ZoeBrewTheme {
        AccountScreen(uiState = previewMemberState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun AccountScreenGuestPreview() {
    ZoeBrewTheme {
        AccountScreen(
            uiState = previewMemberState.copy(session = previewMemberState.session?.copy(isGuest = true), favorites = emptyList()),
            onEvent = {}, navTo = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun NotificationsCardPreview() {
    ZoeBrewPreviewSurface {
        NotificationsCard(NotificationPreferences(), onChange = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun SwitchRowPreview() {
    ZoeBrewPreviewSurface {
        SwitchRow("On", checked = true, onChange = {})
        SwitchRow("Off", checked = false, onChange = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DeleteDialogPreview() {
    ZoeBrewTheme {
        DeleteDialog(onDismiss = {}, onConfirm = {})
    }
}

// endregion
