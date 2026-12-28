package com.zoewave.probase.ashbike.wear.features.rides

import com.google.common.truth.Truth.assertThat
import com.zoewave.ashbike.model.bike.LocationPoint
import com.zoewave.probase.ashbike.wear.features.rides.ui.maps.RoutePlot
import com.zoewave.probase.ashbike.wear.features.rides.ui.maps.roundScale
import com.zoewave.probase.ashbike.wear.features.rides.ui.maps.thinnedTo
import org.junit.Test

class RouteGeometryTest {
    private fun point(lat: Double, lng: Double, seconds: Long) = LocationPoint(lat, lng, null, seconds * 1000)

    @Test
    fun `a route needs two points`() {
        assertThat(RoutePlot.from(emptyList())).isNull()
        assertThat(RoutePlot.from(listOf(point(1.0, 1.0, 0)))).isNull()
    }

    @Test
    fun `east-west distance shrinks with latitude, so shapes are not stretched`() {
        val plot = RoutePlot.from(listOf(point(60.0, 0.0, 0), point(60.01, 0.02, 60)))!!
        assertThat(plot.widthMeters).isWithin(5.0).of(plot.heightMeters)
    }

    @Test
    fun `colour follows real speed`() {
        val plot = RoutePlot.from(
            listOf(point(0.0, 0.0, 0), point(0.001, 0.0, 10), point(0.002, 0.0, 50), point(0.003, 0.0, 55))
        )!!
        assertThat(plot.relativeSpeeds[1]).isEqualTo(0f)
        assertThat(plot.relativeSpeeds[2]).isEqualTo(1f)
        assertThat(plot.relativeSpeeds[0]).isWithin(0.01f).of(0.4286f)
    }

    @Test
    fun `standing still can be drawn`() {
        val plot = RoutePlot.from(listOf(point(5.0, 5.0, 0), point(5.0, 5.0, 0)))!!
        assertThat(plot.scaleToFit(200f, 200f)).isEqualTo(4f)
        assertThat(plot.relativeSpeeds).containsExactly(1f)
    }

    @Test
    fun `thinning keeps both ends`() {
        val thinned = (0..9_999).toList().thinnedTo(400)
        assertThat(thinned).hasSize(400)
        assertThat(thinned.first()).isEqualTo(0)
        assertThat(thinned.last()).isEqualTo(9_999)
    }

    @Test
    fun `scale bar uses round numbers`() {
        assertThat(roundScale(187f)).isEqualTo(100f)
        assertThat(roundScale(620f)).isEqualTo(500f)
        assertThat(roundScale(2.4f)).isEqualTo(2f)
        assertThat(roundScale(0.3f)).isWithin(0.001f).of(0.2f)
    }
}
