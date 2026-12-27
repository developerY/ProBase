package com.zoewave.probase.ashbike.mobile.ui.permission

import android.Manifest
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.zoewave.probase.ashbike.mobile.R

/**
 * The only place the app asks for location. Google Play requires the disclosure to come immediately
 * before the system prompt and to be accepted with a deliberate tap, so nothing else may launch it.
 *
 * Approximate location is enough to enter the app; [content] gets a callback to ask for precise.
 */
@Composable
fun LocationPermissionGate(
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAppSettings: () -> Unit,
    content: @Composable (access: LocationAccess, onRequestPrecise: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var access by remember { mutableStateOf(context.locationAccess()) }
    var declined by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val previous = access
        access = context.locationAccess()
        declined = access == LocationAccess.None
        // Android no longer shows the prompt after repeated refusals; only Settings can change it then.
        val promptBlocked = activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
            activity, Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (previous == LocationAccess.Approximate && access == previous && promptBlocked) {
            onOpenAppSettings()
        }
    }

    // Picks up changes made in system settings.
    LifecycleResumeEffect(Unit) {
        access = context.locationAccess()
        onPauseOrDispose { }
    }

    when {
        access != LocationAccess.None -> content(access) { launcher.launch(LOCATION_PERMISSIONS) }
        declined -> LocationDeclinedScreen(
            onOpenAppSettings = onOpenAppSettings,
            onTryAgain = { declined = false }
        )
        else -> LocationDisclosureScreen(
            onAgree = { launcher.launch(LOCATION_PERMISSIONS) },
            onNotNow = { declined = true },
            onOpenPrivacyPolicy = onOpenPrivacyPolicy
        )
    }
}

@Composable
private fun LocationDisclosureScreen(
    onAgree: () -> Unit,
    onNotNow: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) = PermissionScreen(
    title = stringResource(R.string.applications_ashbike_apps_mobile_location_disclosure_title),
    message = stringResource(R.string.applications_ashbike_apps_mobile_location_disclosure_message)
) {
    TextButton(onClick = onOpenPrivacyPolicy) {
        Text(stringResource(R.string.applications_ashbike_apps_mobile_privacy_policy))
    }
    Button(onClick = onAgree, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.applications_ashbike_apps_mobile_location_disclosure_agree))
    }
    OutlinedButton(onClick = onNotNow, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.applications_ashbike_apps_mobile_location_disclosure_not_now))
    }
}

@Composable
private fun LocationDeclinedScreen(
    onOpenAppSettings: () -> Unit,
    onTryAgain: () -> Unit
) = PermissionScreen(
    title = stringResource(R.string.applications_ashbike_apps_mobile_permission_location_required),
    message = stringResource(R.string.applications_ashbike_apps_mobile_permission_location_required_explanation)
) {
    Button(onClick = onTryAgain, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.applications_ashbike_apps_mobile_permission_try_again))
    }
    OutlinedButton(onClick = onOpenAppSettings, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.applications_ashbike_apps_mobile_permission_open_settings))
    }
}

@Composable
private fun PermissionScreen(title: String, message: String, actions: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(message, style = MaterialTheme.typography.bodyLarge)
        actions()
    }
}

@Composable
fun ApproximateLocationBanner(onRequestPrecise: () -> Unit, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.applications_ashbike_apps_mobile_location_approximate_message),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRequestPrecise) {
                Text(stringResource(R.string.applications_ashbike_apps_mobile_location_approximate_action))
            }
        }
    }
}
