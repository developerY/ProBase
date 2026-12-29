package com.zoewave.probase.seaweed.model.finance

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Deterministic minor-unit money conversion utilities for SeaWeed UI and repository boundaries.
 *
 * Uses [BigDecimal] instead of binary floating-point cent scaling to avoid IEEE-754 decimal
 * truncation errors, and enforces SeaWeed's signed ledger invariant where expenses are stored
 * as negative minor units (`amountCents < 0`) and income as positive minor units (`amountCents > 0`).
 */
object SeaweedMoney {

    fun dollarsToCents(dollars: Double, decimalScale: Int = 2): Long {
        if (!dollars.isFinite()) return 0L
        return BigDecimal.valueOf(dollars)
            .movePointRight(decimalScale)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    fun parseMajorToMinor(input: String, decimalScale: Int = 2): Long? {
        val cleaned = input.trim()
            .replace("$", "")
            .replace(",", "")
            .trim()
        if (cleaned.isEmpty()) return null
        return try {
            BigDecimal(cleaned)
                .movePointRight(decimalScale)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } catch (_: NumberFormatException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    fun minorToMajorBigDecimal(amountMinor: Long, decimalScale: Int = 2): BigDecimal =
        BigDecimal.valueOf(amountMinor, decimalScale)

    fun minorToMajorString(amountMinor: Long, decimalScale: Int = 2): String =
        BigDecimal.valueOf(amountMinor, decimalScale)
            .setScale(decimalScale, RoundingMode.HALF_UP)
            .toPlainString()

    fun minorToUnsignedMajorString(amountMinor: Long, decimalScale: Int = 2): String =
        minorToMajorString(abs(amountMinor), decimalScale)

    /**
     * Converts a positive expense amount in major units into SeaWeed's negative minor-unit
     * expense representation (`amountCents < 0`).
     */
    fun expenseCentsFromMajor(majorAmount: Double, decimalScale: Int = 2): Long {
        val minor = abs(dollarsToCents(majorAmount, decimalScale))
        return if (minor == 0L) 0L else -minor
    }

    /**
     * Parses a user-entered major-unit amount string (e.g. `"42.50"`) into negative minor units
     * (`-4250L`) for expense ledger persistence. Returns `null` if invalid or non-positive.
     */
    fun parsePositiveExpenseCents(input: String, decimalScale: Int = 2): Long? {
        val minor = parseMajorToMinor(input, decimalScale) ?: return null
        if (minor <= 0L) return null
        return -minor
    }
}
