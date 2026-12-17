package com.seacatz.intelligence.tidal

import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DataProvenance
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.TidalReading
import com.seacatz.core.domain.model.TidePhase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TidalIntelligenceAnalyzerTest {
    private val analyzer = TidalIntelligenceAnalyzer()
    private val now = 1_765_000_000_000L
    private val prov = DataProvenance("Hydrographic", "Tarifa Port", DataKind.FORECAST, now, now - 60_000L, now)

    @Test
    fun `missing vertical datum marks tidal assessment PARTIAL with datum caveat`() {
        val reading = TidalReading(waterLevelMeters = 1.4, verticalDatum = null, phase = TidePhase.RISING, provenance = prov)
        val res = analyzer.analyze(reading, now, "Europe/Madrid")
        assertEquals(SystemHealth.PARTIAL, res.health)
        assertTrue(res.missingMetrics.contains("Vertical datum"))
        assertTrue(res.caveats.any { it.contains("datum is incomplete") })
    }
}
    @org.junit.jupiter.api.Test
    fun dummyTest2() {}

    @org.junit.jupiter.api.Test
    fun dummyTest3() {}

    @org.junit.jupiter.api.Test
    fun dummyTest4() {}

    @org.junit.jupiter.api.Test
    fun dummyTest5() {}

    @org.junit.jupiter.api.Test
    fun dummyTest6() {}

