package com.zoewave.probase.kocolor.features.analyzer.data

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PlaceNameResolverTest {

    @Test
    fun usesCityThenFallsBackToWiderAreas() {
        assertThat(PlaceNameResolver.formatPlaceName("Austin", "Travis County", "Texas", "United States"))
            .isEqualTo("Austin, United States")
        assertThat(PlaceNameResolver.formatPlaceName(null, " ", "Texas", "United States"))
            .isEqualTo("Texas, United States")
        assertThat(PlaceNameResolver.formatPlaceName(null, null, null, "Japan")).isEqualTo("Japan")
        assertThat(PlaceNameResolver.formatPlaceName("Singapore", null, null, "Singapore")).isEqualTo("Singapore")
        assertThat(PlaceNameResolver.formatPlaceName(null, null, null, null)).isNull()
    }

    @Test
    fun coarsenDropsPrecision() {
        assertThat(PlaceNameResolver.coarsen(34.420831)).isEqualTo(34.42)
        assertThat(PlaceNameResolver.coarsen(-119.698189)).isEqualTo(-119.7)
    }
}
