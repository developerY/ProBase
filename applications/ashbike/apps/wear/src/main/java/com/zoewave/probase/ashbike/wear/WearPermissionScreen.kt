package com.zoewave.probase.ashbike.wear

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.zoewave.probase.ashbike.wear.data.health.WearPermissions

/** Explains what is collected before Android asks, and only insists on precise location. */
@Composable
fun WearPermissionScreen(onResult: () -> Unit) {
    val activity = LocalActivity.current
    // Android stops showing the prompt after repeated refusals; from then on only settings can help.
    var blocked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        blocked = it[Manifest.permission.ACCESS_FINE_LOCATION] == false &&
            activity?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) == false
        onResult()
    }

    ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
        item { ListHeader { Text(stringResource(R.string.applications_ashbike_apps_wear_permission_title)) } }
        item {
            Text(
                text = stringResource(R.string.applications_ashbike_apps_wear_permission_body),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
        item {
            Button(
                onClick = {
                    if (blocked) activity?.openAppSettings()
                    else launcher.launch(WearPermissions.requested().toTypedArray())
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        if (blocked) R.string.applications_ashbike_apps_wear_permission_settings
                        else R.string.applications_ashbike_apps_wear_permission_continue
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun Activity.openAppSettings() = startActivity(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
)
