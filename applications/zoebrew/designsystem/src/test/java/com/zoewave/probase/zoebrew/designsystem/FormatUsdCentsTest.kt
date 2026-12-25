package com.zoewave.probase.zoebrew.designsystem

import com.zoewave.probase.zoebrew.designsystem.components.formatUsdCents
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUsdCentsTest {
    @Test
    fun `always shows two decimals`() {
        assertEquals("$5.50", formatUsdCents(550))
        assertEquals("$0.05", formatUsdCents(5))
        assertEquals("$0.00", formatUsdCents(0))
        assertEquals("$1234.00", formatUsdCents(123_400))
        assertEquals("-$1.50", formatUsdCents(-150))
    }

    @Test
    fun `does not depend on the phone's language`() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("$5.50", formatUsdCents(550))
        } finally {
            Locale.setDefault(original)
        }
    }
}
