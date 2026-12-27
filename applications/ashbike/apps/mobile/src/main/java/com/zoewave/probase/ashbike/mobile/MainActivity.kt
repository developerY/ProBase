package com.zoewave.probase.ashbike.mobile

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.zoewave.ashbike.mobile.home.ui.HomeViewModel
import com.zoewave.ashbike.mobile.settings.ui.SettingsViewModel
import com.zoewave.probase.ashbike.features.main.PrivacyPolicy
import com.zoewave.probase.ashbike.mobile.ui.components.AshBikeMainScreen
import com.zoewave.probase.ashbike.mobile.ui.permission.LocationAccess
import com.zoewave.probase.ashbike.mobile.ui.permission.LocationPermissionGate
import com.zoewave.probase.core.ui.theme.AshBikeTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // ✅ Nav3: We hoist the core ViewModels here if they need to survive the whole app lifecycle
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Health Connect Privacy Policy Intent Handling
        val action = intent?.action
        if (action == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" || action == Intent.ACTION_VIEW_PERMISSION_USAGE) {
            openPrivacyPolicy()
            finish()
            return
        }

        // Tags all future events from this user's phone (removed per privacy guidelines)

        setContent {
            val theme by settingsViewModel.theme.collectAsStateWithLifecycle()

            AshBikeTheme(theme = theme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LocationPermissionGate(
                        onOpenPrivacyPolicy = ::openPrivacyPolicy,
                        onOpenAppSettings = ::openAppSettings
                    ) { access, onRequestPrecise ->
                        AshBikeMainScreen(
                            isLocationApproximate = access == LocationAccess.Approximate,
                            onRequestPreciseLocation = onRequestPrecise
                        )
                    }
                }
            }
        }
    }

    private fun openPrivacyPolicy() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PrivacyPolicy.URL)))
        } catch (e: ActivityNotFoundException) {
            Log.w("MainActivity", "No browser available for the privacy policy", e)
        }
    }

    private fun openAppSettings() {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            startActivity(this)
        }
    }
}
