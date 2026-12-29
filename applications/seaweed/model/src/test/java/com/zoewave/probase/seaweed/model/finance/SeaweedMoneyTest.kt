package com.zoewave.probase.seaweed.model.finance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeaweedMoneyTest {

    @Test
    fun `dollarsToCents avoids IEEE-754 truncation on problematic decimals`() {
        assertEquals(1999L, SeaweedMoney.dollarsToCents(19.99))
        assertEquals(113L, SeaweedMoney.dollarsToCents(1.13))
        assertEquals(2920L, SeaweedMoney.dollarsToCents(29.20))
        assertEquals(0L, SeaweedMoney.dollarsToCents(Double.NaN))
    }

    @Test
    fun `parseMajorToMinor handles currency symbols commas and multi-scale ISO currencies`() {
        assertEquals(4250L, SeaweedMoney.parseMajorToMinor("$42.50"))
        assertEquals(125000L, SeaweedMoney.parseMajorToMinor("$1,250.00"))
        assertEquals(1580L, SeaweedMoney.parseMajorToMinor("1580", decimalScale = 0)) // JPY
        assertEquals(12345L, SeaweedMoney.parseMajorToMinor("12.345", decimalScale = 3)) // KWD
        assertNull(SeaweedMoney.parseMajorToMinor(""))
        assertNull(SeaweedMoney.parseMajorToMinor("abc"))
    }

    @Test
    fun `minorToUnsignedMajorString preserves scale for 0 2 and 3 decimal currencies`() {
        assertEquals("42.50", SeaweedMoney.minorToUnsignedMajorString(-4250L, decimalScale = 2))
        assertEquals("1580", SeaweedMoney.minorToUnsignedMajorString(-1580L, decimalScale = 0))
        assertEquals("12.345", SeaweedMoney.minorToUnsignedMajorString(-12345L, decimalScale = 3))
    }

    @Test
    fun `expense helpers enforce negative minor-unit ledger invariant`() {
        assertEquals(-4250L, SeaweedMoney.expenseCentsFromMajor(42.50))
        assertEquals(-4250L, SeaweedMoney.expenseCentsFromMajor(-42.50))
        assertEquals(0L, SeaweedMoney.expenseCentsFromMajor(0.0))

        assertEquals(-1999L, SeaweedMoney.parsePositiveExpenseCents("19.99"))
        assertNull(SeaweedMoney.parsePositiveExpenseCents("0"))
        assertNull(SeaweedMoney.parsePositiveExpenseCents("-15.00"))
    }
}
