package com.zoewave.probase.kocolor.features.analyzer.ui

import com.google.android.gms.maps.model.LatLng
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.core.data.repository.travel.LocationRepository
import com.zoewave.probase.kocolor.data.repository.FashionSessionRepository
import com.zoewave.probase.kocolor.features.analyzer.data.PlaceNameResolver
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyzerViewModelLocationTest {

    private val resolver: PlaceNameResolver = mockk()
    private val location: LocationRepository = mockk(relaxed = true) {
        every { currentLocation } returns MutableStateFlow(LatLng(34.420831, -119.698189))
    }
    private val session: FashionSessionRepository = mockk(relaxed = true) {
        every { faceUri } returns MutableStateFlow(null)
        every { hairUri } returns MutableStateFlow(null)
        every { shoesUri } returns MutableStateFlow(null)
        every { clothesUri } returns MutableStateFlow(null)
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun detect() = AnalyzerViewModel(mockk(), mockk(), mockk(), session, location, resolver)
        .apply { onEvent(AnalyzerEvent.OnDetectLocationClicked) }

    @Test
    fun detectedLocationIsAPlaceName() = runTest {
        coEvery { resolver.resolve(any(), any()) } returns "Santa Barbara, United States"
        val state = detect().uiState.first { it.locationName != null }
        assertThat(state.locationName).isEqualTo("Santa Barbara, United States")
        assertThat(state.isLocating).isFalse()
    }

    @Test
    fun failedLookupNeverExposesCoordinates() = runTest {
        coEvery { resolver.resolve(any(), any()) } returns null
        val state = detect().uiState.first { it.locationNotFound }
        assertThat(state.locationName).isNull()
    }
}
