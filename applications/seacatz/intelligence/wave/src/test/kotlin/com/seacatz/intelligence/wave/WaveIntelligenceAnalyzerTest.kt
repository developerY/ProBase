package com.seacatz.intelligence.wave

import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DataProvenance
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.WaveReading
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WaveIntelligenceAnalyzerTest {
    private val analyzer = WaveIntelligenceAnalyzer()
    private val now = 1_765_000_000_000L
    private val prov = DataProvenance("Open-Meteo Marine", "Grid", DataKind.MODEL_ESTIMATE, now, now - 60_000L, now)

    @Test
    fun `offshore model includes breaking-wave caveat and reports missing swell components`() {
        val reading = WaveReading(1.1, 7.0, 248.0, isOffshoreGridModel = true, provenance = prov)
        val res = analyzer.analyze(reading, now)
        assertEquals(SystemHealth.FRESH, res.health)
        assertTrue(res.caveats.any { it.contains("not equivalent to breaking wave") })
        assertTrue(res.missingMetrics.contains("Primary swell component"))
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

