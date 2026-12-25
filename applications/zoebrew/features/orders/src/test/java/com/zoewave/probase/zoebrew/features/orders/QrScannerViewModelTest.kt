package com.zoewave.probase.zoebrew.features.orders

import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.OrderStatus
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class QrScannerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val order = Order("o1", "ZB-1", "4829", "ZB-PKP-TOKEN", "idk", "loc", "Store", "Addr", ServiceMode.DRIVE_THROUGH, null, emptyList(), 0, 0, 0, 0, 0, 0, "Card", "p", OrderStatus.READY_FOR_ARRIVAL, "Window", "", 0, 0)
    private val stores = ZoeBrewSeedCatalog.buildDefaultBundle().locations
    private val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true) {
        every { ordersFlow } returns MutableStateFlow(listOf(order))
    }
    private val catalog = mockk<ZoeBrewCatalogSyncRepository> { every { locationsFlow } returns MutableStateFlow(stores) }
    private val vm = QrScannerViewModel(ordering, catalog)

    @Test
    fun `scanning confirms arrival`() {
        vm.onEvent(QrScannerEvent.ArrivalScanned("o1", "scanned_data"))
        coVerify(exactly = 1) { ordering.confirmArrivalViaQr("o1", "scanned_data") }
        assertTrue(vm.uiState.value.isDone)
    }

    @Test
    fun `typed pickup code must match the order`() {
        vm.onEvent(QrScannerEvent.PickupCodeEntered("o1", "0000"))
        coVerify(exactly = 0) { ordering.confirmArrivalViaQr(any(), any()) }
        assertNotNull(vm.uiState.value.error)

        vm.onEvent(QrScannerEvent.PickupCodeEntered("o1", " 4829 "))
        coVerify(exactly = 1) { ordering.confirmArrivalViaQr("o1", "4829") }
        assertTrue(vm.uiState.value.isDone)
    }

    @Test
    fun `table code selects its store and unknown codes are refused`() {
        vm.onEvent(QrScannerEvent.TableCodeSubmitted("ZB-TABLE-99"))
        assertFalse(vm.uiState.value.isDone)
        assertNotNull(vm.uiState.value.error)

        vm.onEvent(QrScannerEvent.TableCodeSubmitted("zb-table-08"))
        val cafe = stores.single { "ZB-TABLE-08" in it.validTableTokens }
        coVerify(exactly = 1) { ordering.selectLocationAndMode(cafe, ServiceMode.CAFE_TABLE_DELIVERY, "ZB-TABLE-08") }
        assertTrue(vm.uiState.value.isDone)
    }
}
