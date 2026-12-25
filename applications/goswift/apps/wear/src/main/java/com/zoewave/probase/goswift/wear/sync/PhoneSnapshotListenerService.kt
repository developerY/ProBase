package com.zoewave.probase.goswift.wear.sync

import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import com.zoewave.probase.goswift.data.sync.PhoneSnapshotReceiver
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/** Started by Play services when the phone publishes new logs or settings. */
@AndroidEntryPoint
class PhoneSnapshotListenerService : WearableListenerService() {

    @Inject
    lateinit var receiver: PhoneSnapshotReceiver

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        // Runs on a background thread; blocking keeps the service alive until the data is saved
        runBlocking { receiver.applyLatest() }
    }
}
