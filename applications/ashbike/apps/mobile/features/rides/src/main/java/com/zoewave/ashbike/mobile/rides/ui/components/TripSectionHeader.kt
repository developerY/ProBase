package com.zoewave.ashbike.mobile.rides.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.zoewave.ashbike.mobile.rides.R
import com.zoewave.ashbike.mobile.rides.ui.RidesEvent

// —————————————————————————————————————————————————————————
//  SECTION HEADER (Rounded + Elevation)
// —————————————————————————————————————————————————————————
@Composable
fun TripSectionHeader(
    onEvent: (RidesEvent) -> Unit,
    title: String,
    bgColor: Color,
    count: Int? = null,
    rideCount: Int,
    healthConnected: Boolean,            // ← new
    onHealthToggle: () -> Unit           // ← new
) {
    var confirmDeleteAll by rememberSaveable { mutableStateOf(false) }
    if (confirmDeleteAll) {
        DeleteAllDialog(
            rideCount = rideCount,
            onConfirm = {
                confirmDeleteAll = false
                onEvent(RidesEvent.DeleteAll)
            },
            onDismiss = { confirmDeleteAll = false }
        )
    }

    Surface(
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Show “(N) Bike Rides” if count != null
            val label = if (count != null) "($count) $title" else title
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(8.dp)
            )

            // —————————————————————
            //  Health indicator in header
            // —————————————————————
            IconButton(onClick = onHealthToggle) {
                if (healthConnected) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = androidx.compose.ui.res.stringResource(com.zoewave.ashbike.mobile.rides.R.string.applications_ashbike_apps_mobile_features_rides_cd_health_connected),
                        tint = Color(0xFF009688)
                    )
                } else {
                    Box(
                        modifier = Modifier.size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = androidx.compose.ui.res.stringResource(com.zoewave.ashbike.mobile.rides.R.string.applications_ashbike_apps_mobile_features_rides_cd_health_error),
                            tint = Color(0xFFA22116)
                        )
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = androidx.compose.ui.res.stringResource(com.zoewave.ashbike.mobile.rides.R.string.applications_ashbike_apps_mobile_features_rides_cd_connect_health)
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            IconButton(onClick = { confirmDeleteAll = true }, enabled = rideCount > 0) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = androidx.compose.ui.res.stringResource(com.zoewave.ashbike.mobile.rides.R.string.applications_ashbike_apps_mobile_features_rides_cd_delete_all)
                )
            }
        }
    }
}

@Composable
private fun DeleteAllDialog(rideCount: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.applications_ashbike_apps_mobile_features_rides_delete_all_title)) },
        text = {
            Text(
                pluralStringResource(
                    R.plurals.applications_ashbike_apps_mobile_features_rides_delete_all_message, rideCount, rideCount
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.applications_ashbike_apps_mobile_features_rides_delete_all_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.applications_ashbike_apps_mobile_features_rides_delete_all_cancel))
            }
        }
    )
}

/*
@Preview
@Composable
fun TripSectionHeaderPreview() {
    TripSectionHeader(
        onEvent = {},
        title = "Bike Rides",
        bgColor = Color.LightGray,
        count = 5,
        rideCount = 5,
        healthConnected = true,
        onHealthToggle = {}
    )
}
*/

