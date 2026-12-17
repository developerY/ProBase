package com.seacatz.intelligence.water

import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DataProvenance
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.WaterQualityStatus
import com.seacatz.core.domain.model.WaterReading
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WaterIntelligenceAnalyzerTest {
    private val analyzer = WaterIntelligenceAnalyzer()
    private val now = 1_765_000_000_000L
    private val prov = DataProvenance("Copernicus", "SST Grid", DataKind.MODEL_ESTIMATE, now, now - 60_000L, now)

    @Test
    fun `never reports good water quality without authority and sample date`() {
        val reading = WaterReading(
            seaSurfaceTempC = 16.8,
            waterQualityStatus = WaterQualityStatus.GOOD,
            waterQualityAuthority = null,
            waterQualitySampleDate = null,
            provenance = prov,
        )
        val res = analyzer.analyze(reading, now)
        assertEquals(SystemHealth.PARTIAL, res.health)
        assertTrue(res.summary.contains("Quality missing"))
        assertTrue(res.missingMetrics.contains("Water quality"))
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

