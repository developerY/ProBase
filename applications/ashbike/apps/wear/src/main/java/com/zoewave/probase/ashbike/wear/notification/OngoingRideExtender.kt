package com.zoewave.probase.ashbike.wear.notification

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.zoewave.ashbike.model.bike.BikeRideInfo
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.features.main.service.RideNotificationExtender
import com.zoewave.probase.ashbike.wear.MainActivity
import com.zoewave.probase.ashbike.wear.R
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Shows a recording ride on the watch face and in recent apps, with a running timer. */
@Singleton
class OngoingRideExtender @Inject constructor(
    @ApplicationContext private val context: Context,
    settings: AppSettingsRepository
) : RideNotificationExtender {

    private val units = settings.unitsFlow.map(UnitSystem::fromSetting)
        .stateIn(CoroutineScope(SupervisorJob() + Dispatchers.Default), SharingStarted.Eagerly, UnitSystem.METRIC)

    override fun extend(
        builder: NotificationCompat.Builder,
        notificationId: Int,
        ride: BikeRideInfo,
        activeMillis: Long
    ) {
        val unit = units.value
        val distance = String.format(
            Locale.getDefault(), "%.1f %s", unit.distance(ride.currentTripDistance * 1000f), unit.distanceLabel
        )
        // Return to the running screen instead of clearing it, as the shared intent does.
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        builder.setContentText(distance).setContentIntent(open).setCategory(NotificationCompat.CATEGORY_WORKOUT)

        val now = SystemClock.elapsedRealtime()
        val startedAt = now - activeMillis
        val timer = if (ride.isPaused) Status.StopwatchPart(startedAt, now) else Status.StopwatchPart(startedAt)
        OngoingActivity.Builder(context, notificationId, builder)
            .setStaticIcon(R.drawable.ic_bike)
            .setTouchIntent(open)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setStatus(
                Status.Builder()
                    .addTemplate("#time#")
                    .addPart("time", timer)
                    .build()
            )
            .build()
            .apply(context)
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface OngoingRideModule {
    @Binds
    fun bindExtender(impl: OngoingRideExtender): RideNotificationExtender
}
