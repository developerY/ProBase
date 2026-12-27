package com.zoewave.probase.ashbike.wear


import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.zoewave.probase.ashbike.wear.complication.AshBikeComplicationService
import com.zoewave.probase.ashbike.wear.data.sync.PendingRideSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.zoewave.probase.ashbike.features.main.service.BikeServiceManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var serviceManager: BikeServiceManager
    @Inject lateinit var pendingRideSync: PendingRideSync

    private var ready = false
    private var bound = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AshBikeWearUI(onReady = ::onReady) }
    }

    private fun onReady() {
        if (ready) return
        ready = true
        bindIfReady()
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
        // The last ride may have changed while the app was open.
        ComplicationDataSourceUpdateRequester
            .create(this, ComponentName(this, AshBikeComplicationService::class.java))
            .requestUpdateAll()
    }
}
