package com.zoewave.probase.zoebrew.features.locations

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.Coordinates
import com.zoewave.probase.zoebrew.model.LocationOperationalStatus
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository

class LocationsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `search matches fields`() = runTest {
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val prefs = mockk<ZoeBrewPreferencesRepository>()
        every { prefs.selectedServiceModeFlow } returns MutableStateFlow(ServiceMode.DRIVE_THROUGH)

        val loc = ZoeBrewLocation(
            locationId = "l1", displayName = "Name", shortSelectorName = "N", addressLine = "123 Main St", distanceLabel = "1mi", coordinates = Coordinates(0.0, 0.0), 
            hoursLabel = "Open", statusOverline = "Stat", operationalStatus = LocationOperationalStatus.OPEN,
            estimatedPrepMinutes = 5, estimatedWindowLabel = "Window", primaryFormat = ServiceMode.WALK_UP_KIOSK, supportedServiceModes = emptyList(), capabilities = emptyList(), 
            fulfillmentBadgeSecondary = "badge", activeMenuSummary = "menu", stationInterruptionNotice = null, pickupInstructionsByMode = emptyMap(), validTableTokens = emptyList(), contactPhone = "phone", accessibilityNote = "note",
            city = "San Francisco", postalCode = "94123", taxRate = 0.09
        )

        every { catalog.locationsFlow } returns MutableStateFlow(listOf(loc))
        every { ordering.selectedLocationFlow } returns MutableStateFlow(loc)

        val vm = LocationsViewModel(catalog, ordering, prefs)
        
        vm.uiState.test {
            var initialState = awaitItem()
            if (initialState.locations.isEmpty()) initialState = awaitItem()
            assertEquals(1, initialState.locations.size)
            assertEquals("l1", initialState.selectedLocationId)
            assertEquals("falls back when the store lacks the saved mode", ServiceMode.WALK_UP_KIOSK, initialState.selectedServiceMode)

            vm.onEvent(LocationsEvent.SearchChanged("94123"))
            val searchedState = awaitItem()
            assertEquals(1, searchedState.locations.size)

            vm.onEvent(LocationsEvent.SearchChanged("XYZ"))
            val missingState = awaitItem()
            assertEquals(0, missingState.locations.size)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `select location delegates to ordering repository`() = runTest {
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)
        val prefs = mockk<ZoeBrewPreferencesRepository>()
        every { prefs.selectedServiceModeFlow } returns MutableStateFlow(ServiceMode.DRIVE_THROUGH)

        val loc = ZoeBrewLocation(
            locationId = "l1", displayName = "Name", shortSelectorName = "N", addressLine = "123 Main St", distanceLabel = "1mi", coordinates = Coordinates(0.0, 0.0),
            hoursLabel = "Open", statusOverline = "Stat", operationalStatus = LocationOperationalStatus.OPEN,
            estimatedPrepMinutes = 5, estimatedWindowLabel = "Window", primaryFormat = ServiceMode.WALK_UP_KIOSK, supportedServiceModes = emptyList(), capabilities = emptyList(),
            fulfillmentBadgeSecondary = "badge", activeMenuSummary = "menu", stationInterruptionNotice = null, pickupInstructionsByMode = emptyMap(), validTableTokens = emptyList(), contactPhone = "phone", accessibilityNote = "note",
            city = "San Francisco", postalCode = "94123", taxRate = 0.09
        )

        val vm = LocationsViewModel(catalog, ordering, prefs)
        vm.onEvent(LocationsEvent.Select(loc, ServiceMode.WALK_UP_KIOSK))

        coVerify(exactly = 1) { ordering.selectLocationAndMode(loc, ServiceMode.WALK_UP_KIOSK) }
    }
}
