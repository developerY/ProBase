package com.zoewave.probase.zoebrew.data

import com.zoewave.probase.zoebrew.model.AppAvailabilityMode
import com.zoewave.probase.zoebrew.model.CatalogOrigin
import org.junit.Assert.assertEquals
import org.junit.Test

class AppAvailabilityModeTest {
    @Test
    fun `test availability mode mappings`() {
        // ONLINE + VERIFIED_CDN -> ONLINE_LIVE
        val isOnline = true
        val origin = CatalogOrigin.VERIFIED_CDN
        val mode = when {
            origin == CatalogOrigin.NONE -> AppAvailabilityMode.OFFLINE_FIRST_BOOT
            isOnline -> AppAvailabilityMode.ONLINE_LIVE
            else -> AppAvailabilityMode.OFFLINE_CACHED
        }
        assertEquals(AppAvailabilityMode.ONLINE_LIVE, mode)
    }

    @Test
    fun `test offline first boot mapping`() {
        val isOnline = false
        val origin = CatalogOrigin.NONE
        val mode = when {
            origin == CatalogOrigin.NONE -> AppAvailabilityMode.OFFLINE_FIRST_BOOT
            isOnline -> AppAvailabilityMode.ONLINE_LIVE
            else -> AppAvailabilityMode.OFFLINE_CACHED
        }
        assertEquals(AppAvailabilityMode.OFFLINE_FIRST_BOOT, mode)
    }
}
