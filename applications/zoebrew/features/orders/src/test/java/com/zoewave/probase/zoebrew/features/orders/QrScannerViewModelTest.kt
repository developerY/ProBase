package com.zoewave.probase.zoebrew.features.orders

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class QrScannerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `DRIVE_THROUGH_ARRIVAL calls confirmArrivalViaQr`() = runTest {
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val vm = QrScannerViewModel(ordering)
        
        vm.confirmArrival("o1", "scanned_data")

        coVerify { ordering.confirmArrivalViaQr("o1", "scanned_data") }
        
        vm.status.test {
            val s = awaitItem()
            if (s == null) {
                assertEquals("Arrival Confirmed", awaitItem())
            } else {
                assertEquals("Arrival Confirmed", s)
            }
            cancelAndIgnoreRemainingEvents()
        }
    }
}
