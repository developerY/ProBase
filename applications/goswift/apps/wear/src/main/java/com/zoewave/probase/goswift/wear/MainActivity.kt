package com.zoewave.probase.goswift.wear

import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.features.main.graphics.ProvideDisplayPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.zoewave.probase.goswift.data.sync.PhoneSnapshotReceiver
import com.zoewave.probase.goswift.wear.ui.GoSwiftWearMainScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    @Inject
    lateinit var phoneSnapshotReceiver: PhoneSnapshotReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { phoneSnapshotReceiver.applyLatest() }
        }
        setContent {
            ProvideDisplayPreferences(preferencesRepository) {
                GoSwiftWearMainScreen()
            }
        }
    }
}
