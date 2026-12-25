package com.zoewave.probase.zoebrew.designsystem.components

import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.model.AppAvailabilityMode

/** App-wide conditions worth telling the customer about, most important first. */
enum class AppNotice(
    val message: String,
    val isBusy: Boolean = false,
    val canRetry: Boolean = false,
    val canDismiss: Boolean = false
) {
    LOADING("Loading ZoeBrew stores & menu…", isBusy = true),
    CHECKING("Checking for menu updates…", isBusy = true),
    MENU_FAILED("Couldn't load the menu.", canRetry = true),
    OFFLINE_PREVIEW("You're offline — previewing ZoeBrew. Connect to load live stores & menu.", canRetry = true),
    OFFLINE("Offline — showing saved menu. Reconnect to confirm prices and order.", canRetry = true),
    MENU_UNREADABLE("Part of the menu couldn't be read. Retry to load it again.", canRetry = true),
    PERSONAL_DATA_UNREADABLE("Some of your saved orders, cart or favorites couldn't be read.", canDismiss = true),
    MENU_NOT_UPDATED("Couldn't check for menu updates. Prices may be out of date.", canRetry = true, canDismiss = true)
}

@Composable
fun ZoeBrewStatusBar(
    notice: AppNotice?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = notice != null) {
        // Kept so the text doesn't vanish before the bar has finished closing.
        var shown by remember { mutableStateOf(notice) }
        if (notice != null) shown = notice
        shown?.let { current ->
            Surface(color = ZoeBrewPalette.WarmGold, contentColor = ZoeBrewPalette.WarmGoldText, modifier = modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (current.isBusy) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = ZoeBrewPalette.WarmGoldText)
                    } else {
                        Icon(ZoeBrewIcons.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = current.message,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    if (current.canRetry) ZoeBrewTextLink("Retry", onRetry)
                    if (current.canDismiss) ZoeBrewTextLink("Dismiss", onDismiss)
                }
            }
        }
    }
}

fun Modifier.offlineGrayedOut(isDisabled: Boolean): Modifier = if (isDisabled) {
    this
        .alpha(0.45f)
        .semantics {
            disabled()
            stateDescription = "Unavailable offline"
        }
} else {
    this
}

@Composable
fun ZoeBrewOfflineActionButton(
    text: String,
    onClick: () -> Unit,
    requiresNetwork: Boolean,
    availabilityMode: AppAvailabilityMode,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val isOfflineGated = requiresNetwork && availabilityMode != AppAvailabilityMode.ONLINE_LIVE
    val isDisabled = !enabled || isOfflineGated

    Box(modifier = modifier.offlineGrayedOut(isDisabled)) {
        ZoeBrewPrimaryButton(
            text = if (isOfflineGated) "$text (Offline)" else text,
            onClick = onClick,
            enabled = !isDisabled
        )
    }
}

// region Previews

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewStatusBarPreview() {
    ZoeBrewPreviewSurface {
        AppNotice.entries.forEach { ZoeBrewStatusBar(it, onRetry = {}, onDismiss = {}) }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewOfflineActionButtonPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewOfflineActionButton("Place Order", {}, requiresNetwork = true, AppAvailabilityMode.ONLINE_LIVE)
        ZoeBrewOfflineActionButton("Place Order", {}, requiresNetwork = true, AppAvailabilityMode.OFFLINE_CACHED)
    }
}

// endregion
