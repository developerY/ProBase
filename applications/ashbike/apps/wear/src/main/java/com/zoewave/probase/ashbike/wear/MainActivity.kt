package com.zoewave.probase.ashbike.wear


import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.zoewave.probase.ashbike.wear.data.sync.PendingRideSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.zoewave.probase.ashbike.features.main.service.BikeForegroundService
import com.zoewave.probase.ashbike.features.main.service.BikeServiceManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var serviceManager: BikeServiceManager
    @Inject lateinit var pendingRideSync: PendingRideSync

    private var ready = false
    private var bound = false
    private var startRequested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated activity still has its old intent, which must not start another ride.
        if (savedInstanceState == null) readIntent(intent)
        setContent { AshBikeWearUI(onReady = ::onReady) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
        if (ready) startRequestedRide()
    }

    private fun readIntent(intent: Intent) {
        // Recent apps repeats the original intent, long after the tile was tapped.
        val isRepeated = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (!isRepeated && intent.getBooleanExtra(EXTRA_START_RIDE, false)) startRequested = true
    }

    /** From the tile. The service ignores this if a ride is already recording. */
    private fun startRequestedRide() {
        if (!startRequested) return
        startRequested = false
        serviceManager.sendCommand(BikeForegroundService.ACTION_START_RIDE)
    }

    private fun onReady() {
        if (ready) return
        ready = true
        bindIfReady()
        startRequestedRide()
        lifecycleScope.launch(Dispatchers.IO) { pendingRideSync.resendAll() }
    }

    override fun onStart() {
        super.onStart()
        bindIfReady()
    }

    // The service reads sensors as soon as it is created, so it must wait for permission.
    private fun bindIfReady() {
        if (!ready || bound || !lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)) return
        serviceManager.bindService(this)
        bound = true
    }

    override fun onStop() {
        super.onStop()
        if (bound) {
            serviceManager.unbindService(this)
            bound = false
        }
    }

    companion object {
        const val EXTRA_START_RIDE = "com.zoewave.probase.ashbike.wear.START_RIDE"
    }
}
