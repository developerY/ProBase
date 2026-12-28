package com.zoewave.probase.ashbike.mobile.ui.permission

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Test

class LocationAccessTest {

    @Test
    fun `approximate location is distinguished from precise and none`() {
        assertEquals(LocationAccess.Precise, locationAccess(fineGranted = true, coarseGranted = true))
        assertEquals(LocationAccess.Approximate, locationAccess(fineGranted = false, coarseGranted = true))
        assertEquals(LocationAccess.None, locationAccess(fineGranted = false, coarseGranted = false))
    }

    @Test
    fun `fine and coarse are requested together`() {
        assertEquals(
            setOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            LOCATION_PERMISSIONS.toSet()
        )
    }
}
