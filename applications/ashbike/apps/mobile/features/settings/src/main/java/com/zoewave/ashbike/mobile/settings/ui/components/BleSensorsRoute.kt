package com.zoewave.ashbike.mobile.settings.ui.components

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zoewave.ashbike.mobile.settings.R
import com.zoewave.ashbike.mobile.settings.ui.BleSensorsEvent
import com.zoewave.ashbike.mobile.settings.ui.BleSensorsViewModel

@Composable
fun BleSensorsRoute(
    viewModel: BleSensorsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var hasPermissions by remember { mutableStateOf(false) }
    var permissionsDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermissions = results[Manifest.permission.BLUETOOTH_SCAN] == true &&
                         results[Manifest.permission.BLUETOOTH_CONNECT] == true
        permissionsDenied = !hasPermissions
    }

    LifecycleResumeEffect(Unit) {
        val scanGranted = context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val connectGranted = context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == android.content.pm.PackageManager.PERMISSION_GRANTED
        hasPermissions = scanGranted && connectGranted
        if (hasPermissions) permissionsDenied = false
        onPauseOrDispose { }
    }

    Column(modifier = Modifier.padding(16.dp)) {
        if (!hasPermissions) {
            Text(
                text = "BLE Status: Not Scanning",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            if (permissionsDenied) {
                Text(
                    text = "Bluetooth permissions are denied. Please enable them in settings.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = android.net.Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }) {
                    Text("Open Settings")
                }
            } else {
                Button(onClick = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.BLUETOOTH_SCAN,
                            Manifest.permission.BLUETOOTH_CONNECT
                        )
                    )
                }) {
                    Text("Grant Bluetooth Permissions")
                }
            }
        } else {
            // Real UI
            Text("BLE Status: Ready")

            Button(
                onClick = {
                    if (uiState.isScanning) viewModel.onEvent(BleSensorsEvent.StopScan)
                    else viewModel.onEvent(BleSensorsEvent.StartScan)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (uiState.isScanning) "Stop Scan" else "Live Scan")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Discovered Sensors", style = MaterialTheme.typography.titleMedium)
            uiState.discoveredSensors.forEach { sensor ->
                Text("- $sensor")
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Saved / Connected Sensors", style = MaterialTheme.typography.titleMedium)
            uiState.connectedSensors.forEach { sensor ->
                Text("- $sensor")
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { /* Write NFC logic */ }) {
                Text("Write NFC Tag")
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { /* Tap NFC to pair */ }) {
                Text("Tap NFC Sensor to Pair")
            }
        }
    }
}
