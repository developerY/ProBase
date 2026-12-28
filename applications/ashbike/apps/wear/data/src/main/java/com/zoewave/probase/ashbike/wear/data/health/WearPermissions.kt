package com.zoewave.probase.ashbike.wear.data.health

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object WearPermissions {

    /** Android 16 replaced BODY_SENSORS with a permission for each kind of reading. */
    fun heartRate(sdk: Int = Build.VERSION.SDK_INT): String =
        if (sdk >= Build.VERSION_CODES.BAKLAVA) READ_HEART_RATE else Manifest.permission.BODY_SENSORS

    /**
     * Everything asked for before the first ride. Only precise location is needed to record; the
     * others add heart rate, the watch's own speed reading, and the ride notification.
     */
    fun requested(sdk: Int = Build.VERSION.SDK_INT): List<String> = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        heartRate(sdk),
        Manifest.permission.ACTIVITY_RECOGNITION,
        Manifest.permission.POST_NOTIFICATIONS
    )

    fun canRecordRides(context: Context) = context.has(Manifest.permission.ACCESS_FINE_LOCATION)

    fun canReadHeartRate(context: Context) = context.has(heartRate())

    fun canReadSpeed(context: Context) = context.has(Manifest.permission.ACTIVITY_RECOGNITION)

    private fun Context.has(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private const val READ_HEART_RATE = "android.permission.health.READ_HEART_RATE"
}
