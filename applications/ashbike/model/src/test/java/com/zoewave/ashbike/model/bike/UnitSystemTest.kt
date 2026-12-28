package com.zoewave.ashbike.model.bike

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitSystemTest {
    @Test
    fun `reads what both apps store`() {
        assertEquals(UnitSystem.METRIC, UnitSystem.fromSetting("Metric (SI)"))
        assertEquals(UnitSystem.IMPERIAL, UnitSystem.fromSetting("Imperial"))
        assertEquals(UnitSystem.IMPERIAL, UnitSystem.fromSetting("Imperial (English)"))
    }

    @Test
    fun `converts for display`() {
        assertEquals(10f, UnitSystem.IMPERIAL.distance(16_093.44f), 0.001f)
        assertEquals(25f, UnitSystem.IMPERIAL.speed(40.2336f), 0.001f)
        assertEquals(328.084f, UnitSystem.IMPERIAL.elevation(100f), 0.001f)
        assertEquals(1.5f, UnitSystem.METRIC.distance(1_500f), 0f)
    }
}
