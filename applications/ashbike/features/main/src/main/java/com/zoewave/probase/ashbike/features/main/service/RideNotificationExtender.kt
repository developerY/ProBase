package com.zoewave.probase.ashbike.features.main.service

import androidx.core.app.NotificationCompat
import com.zoewave.ashbike.model.bike.BikeRideInfo
import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Lets an app add platform features to the ride notification. Only the watch provides one. */
interface RideNotificationExtender {
    /** @param activeMillis how long the ride has been moving, without pauses. */
    fun extend(builder: NotificationCompat.Builder, notificationId: Int, ride: BikeRideInfo, activeMillis: Long)
}

@Module
@InstallIn(SingletonComponent::class)
interface RideNotificationExtenderModule {
    @BindsOptionalOf
    fun optionalExtender(): RideNotificationExtender
}
