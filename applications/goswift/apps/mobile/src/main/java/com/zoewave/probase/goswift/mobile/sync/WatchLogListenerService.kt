package com.zoewave.probase.goswift.mobile.sync

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import com.zoewave.probase.goswift.data.sync.PhoneSnapshotPublisher
import com.zoewave.probase.goswift.data.sync.WatchLog
import com.zoewave.probase.goswift.data.sync.WatchLogReceiver
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/** Started by Play services when a watch log arrives, even if GoSwift is not open. */
@AndroidEntryPoint
class WatchLogListenerService : WearableListenerService() {

    @Inject
    lateinit var receiver: WatchLogReceiver

    @Inject
    lateinit var publisher: PhoneSnapshotPublisher

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val items = dataEvents
            .filter { it.type == DataEvent.TYPE_CHANGED }
            .map { it.dataItem.freeze() }
            .filter { it.uri.path.orEmpty().startsWith(WatchLog.PATH_PREFIX) }
        // Runs on a background thread; blocking keeps the service alive until the logs are saved
        if (items.isEmpty()) return
        runBlocking {
            items.forEach { receiver.import(it) }
            // Now, because the process may be stopped before the automatic publish runs
            publisher.publish()
        }
    }
}
