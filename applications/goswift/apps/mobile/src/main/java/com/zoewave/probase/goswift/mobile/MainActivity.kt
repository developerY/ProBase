package com.zoewave.probase.goswift.mobile

import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.features.main.graphics.ProvideDisplayPreferences
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.zoewave.probase.goswift.data.ThemeMode
import com.zoewave.probase.goswift.data.ThemeRepository
import com.zoewave.probase.goswift.data.sync.WatchLogReceiver
import com.zoewave.probase.goswift.features.main.navigation.GoSwiftDestination
import com.zoewave.probase.goswift.mobile.ui.components.GoSwiftMainScreen
import com.zoewave.probase.goswift.mobile.ui.components.PreAlphaNoticeDialog
import com.zoewave.probase.goswift.mobile.ui.theme.GoSwiftTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var themeRepository: ThemeRepository

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    @Inject
    lateinit var watchLogReceiver: WatchLogReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialDestination = resolveInitialDestination(intent)
        val appVersionName = resolveVersionName()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { watchLogReceiver.importPending() }
        }

        setContent {
            val themeMode by themeRepository.themeMode.collectAsState()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            // Shown on every fresh app open; saveable so rotation doesn't re-trigger it.
            // Skipped for Health Connect privacy deep links, which must land directly on HealthSync.
            var showPreAlphaNotice by rememberSaveable {
                mutableStateOf(initialDestination == GoSwiftDestination.Home)
            }

            GoSwiftTheme(themeMode = themeMode) {
                ProvideDisplayPreferences(preferencesRepository) {
                    GoSwiftMainScreen(initialDestination = initialDestination)
                }

                if (showPreAlphaNotice) {
                    PreAlphaNoticeDialog(
                        versionName = appVersionName,
                        onDismiss = { showPreAlphaNotice = false }
                    )
                }
            }
        }
    }

    private fun resolveVersionName(): String? = runCatching {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0)).versionName
    }.getOrNull()

    private fun resolveInitialDestination(launchIntent: Intent?): GoSwiftDestination {
        val action = launchIntent?.action.orEmpty()
        return if (
            action == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" ||
            action == Intent.ACTION_VIEW_PERMISSION_USAGE
        ) {
            GoSwiftDestination.HealthSync
        } else {
            GoSwiftDestination.Home
        }
    }
}
