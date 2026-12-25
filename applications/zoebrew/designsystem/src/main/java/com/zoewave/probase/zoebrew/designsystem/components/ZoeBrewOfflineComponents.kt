package com.zoewave.probase.zoebrew.designsystem.components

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

@Composable
fun ZoeBrewOfflineStatusBar(
    availabilityMode: AppAvailabilityMode,
    isOnline: Boolean,
    onRetrySync: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isOfflineMode = availabilityMode != AppAvailabilityMode.ONLINE_LIVE
    AnimatedVisibility(visible = isOfflineMode) {
        Surface(
            color = when (availabilityMode) {
                AppAvailabilityMode.OFFLINE_CACHED -> ZoeBrewPalette.WarmGoldText.copy(alpha = 0.15f)
                AppAvailabilityMode.OFFLINE_FIRST_BOOT -> ZoeBrewPalette.WarmGoldText.copy(alpha = 0.25f)
                else -> ZoeBrewPalette.StoneSurface
            },
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (availabilityMode == AppAvailabilityMode.OFFLINE_FIRST_BOOT && isOnline) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ZoeBrewPalette.DeepGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Loading ZoeBrew stores & menu…",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZoeBrewPalette.DeepGreen
                        )
                    } else {
                        Icon(
                            imageVector = ZoeBrewIcons.CloudOff,
                            contentDescription = null,
                            tint = ZoeBrewPalette.DeepGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (availabilityMode) {
                                AppAvailabilityMode.OFFLINE_CACHED -> "Offline — showing saved menu. Reconnect to confirm prices and order."
                                AppAvailabilityMode.OFFLINE_FIRST_BOOT -> "You're offline — previewing ZoeBrew. Connect to load live stores & menu."
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ZoeBrewPalette.DeepGreen
                        )
                    }
                }
                TextButton(
                    onClick = onRetrySync,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Retry",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZoeBrewPalette.DeepGreen
                    )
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
private fun ZoeBrewOfflineStatusBarPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewOfflineStatusBar(AppAvailabilityMode.OFFLINE_CACHED, isOnline = false)
        ZoeBrewOfflineStatusBar(AppAvailabilityMode.OFFLINE_FIRST_BOOT, isOnline = false)
        ZoeBrewOfflineStatusBar(AppAvailabilityMode.OFFLINE_FIRST_BOOT, isOnline = true)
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
