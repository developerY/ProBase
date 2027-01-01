package com.zoewave.probase.goswift.data.caffeine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MeasurementUnitSystem {
    METRIC,
    IMPERIAL
}

object BodyMeasurementConverter {
    private const val LBS_PER_KG = 2.20462262185
    private const val CM_PER_INCH = 2.54
    private const val ML_PER_FL_OZ = 29.5735295625

    const val MIN_AGE_YEARS = 16
    const val MAX_AGE_YEARS = 120
    const val MIN_WEIGHT_KG = 30.0
    const val MAX_WEIGHT_KG = 250.0
    const val MIN_WEIGHT_LBS = 67.0   // 30.39 kg -> safely inside canonical range
    const val MAX_WEIGHT_LBS = 551.0  // 249.93 kg -> safely inside canonical range
    const val MIN_HEIGHT_CM = 120.0
    const val MAX_HEIGHT_CM = 230.0

    fun kgToLbs(kg: Double): Double {
        require(kg.isFinite() && kg >= 0.0) { "kg must be finite and non-negative." }
        return kg * LBS_PER_KG
    }

    fun lbsToKg(lbs: Double): Double {
        require(lbs.isFinite() && lbs >= 0.0) { "lbs must be finite and non-negative." }
        return lbs / LBS_PER_KG
    }

    /**
     * Converts centimeters to (feet, inches), carrying 12 inches cleanly into +1 foot
     * so 182.5 cm formats as (6, 0) instead of (5, 12).
     */
    fun cmToFeetAndInches(cm: Double): Pair<Int, Int> {
        require(cm.isFinite() && cm >= 0.0) { "cm must be finite and non-negative." }
        val totalInches = (cm / CM_PER_INCH).roundToInt()
        return (totalInches / 12) to (totalInches % 12)
    }

    fun feetAndInchesToCm(feet: Int, inches: Int): Double {
        require(feet >= 0 && inches in 0..11) { "feet must be >= 0 and inches in 0..11." }
        return (feet * 12 + inches) * CM_PER_INCH
    }

    fun mlToFlOz(ml: Int): Int {
        require(ml >= 0) { "ml must be non-negative." }
        return (ml / ML_PER_FL_OZ).roundToInt()
    }

    /**
     * Formats weight cleanly without trailing ".0" (e.g. 70.0 -> "70", 154.3 -> "154.3").
     */
    fun formatWeightDisplay(weightKg: Double, unitSystem: MeasurementUnitSystem): String {
        val value = when (unitSystem) {
            MeasurementUnitSystem.METRIC -> weightKg
            MeasurementUnitSystem.IMPERIAL -> kgToLbs(weightKg)
        }
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.roundToInt()) < 1e-6) {
            rounded.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    fun flOzToMl(flOz: Int): Int {
        require(flOz >= 0) { "flOz must be non-negative." }
        return (flOz * ML_PER_FL_OZ).roundToInt()
    }

    fun volumeUnit(unitSystem: MeasurementUnitSystem): String = when (unitSystem) {
        MeasurementUnitSystem.METRIC -> "mL"
        MeasurementUnitSystem.IMPERIAL -> "fl oz"
    }

    /** For charts, which round their own labels. */
    fun volumeValue(ml: Double, unitSystem: MeasurementUnitSystem): Double = when (unitSystem) {
        MeasurementUnitSystem.METRIC -> ml
        MeasurementUnitSystem.IMPERIAL -> ml / ML_PER_FL_OZ
    }

    /** The amount without its unit. A small amount shows as "<1" instead of a misleading 0. */
    fun formatVolumeNumber(ml: Int, unitSystem: MeasurementUnitSystem): String = when (unitSystem) {
        MeasurementUnitSystem.METRIC -> "$ml"
        MeasurementUnitSystem.IMPERIAL -> if (ml > 0 && mlToFlOz(ml) == 0) "<1" else "${mlToFlOz(ml)}"
    }

    fun formatVolume(ml: Int, unitSystem: MeasurementUnitSystem): String =
        "${formatVolumeNumber(ml, unitSystem)} ${volumeUnit(unitSystem)}"
}
