package com.zoewave.probase.ashbike.mobile.ui.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

enum class LocationAccess { None, Approximate, Precise }

/** Fine and coarse are requested together so Android can offer both choices. */
internal val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

internal fun locationAccess(fineGranted: Boolean, coarseGranted: Boolean): LocationAccess = when {
    fineGranted -> LocationAccess.Precise
    coarseGranted -> LocationAccess.Approximate
    else -> LocationAccess.None
}

internal fun Context.locationAccess(): LocationAccess = locationAccess(
    fineGranted = isGranted(Manifest.permission.ACCESS_FINE_LOCATION),
    coarseGranted = isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
)

private fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
