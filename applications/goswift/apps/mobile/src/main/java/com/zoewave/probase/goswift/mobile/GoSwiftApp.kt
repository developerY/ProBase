package com.zoewave.probase.goswift.mobile

import android.app.Application
import com.zoewave.probase.goswift.data.sync.PhoneSnapshotPublisher
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class GoSwiftApp : Application() {

    @Inject
    lateinit var phoneSnapshotPublisher: PhoneSnapshotPublisher

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch { phoneSnapshotPublisher.publishOnChanges() }
    }
}
