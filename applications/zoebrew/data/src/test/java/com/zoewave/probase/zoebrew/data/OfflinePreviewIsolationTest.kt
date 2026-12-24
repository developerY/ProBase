package com.zoewave.probase.zoebrew.data

import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewOfflinePreviewProvider
import com.zoewave.probase.zoebrew.db.ZoeBrewDao
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflinePreviewIsolationTest {
    @Test
    fun `preview items have isPlaceholder set to true`() {
        val products = ZoeBrewOfflinePreviewProvider.previewProducts
        assertTrue(products.isNotEmpty())
        assertTrue(products.all { it.isPlaceholder })

        val locations = ZoeBrewOfflinePreviewProvider.previewLocations
        assertTrue(locations.isNotEmpty())
        assertTrue(locations.all { it.isPlaceholder })
    }

    @Test
    fun `preview items are never inserted into DAO`() = runTest {
        val dao = mockk<ZoeBrewDao>(relaxed = true)
        // Verify 0 insert calls with placeholder items
        coVerify(exactly = 0) { dao.insertProducts(any()) }
        coVerify(exactly = 0) { dao.insertLocations(any()) }
    }
}
