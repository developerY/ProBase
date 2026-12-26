package com.zoewave.probase.goswift.wear.sync

import com.zoewave.probase.goswift.data.sync.DataLayerWatchLogSender
import com.zoewave.probase.goswift.data.sync.WatchLogSender
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface WearSyncModule {
    @Binds
    fun bindWatchLogSender(impl: DataLayerWatchLogSender): WatchLogSender
}
