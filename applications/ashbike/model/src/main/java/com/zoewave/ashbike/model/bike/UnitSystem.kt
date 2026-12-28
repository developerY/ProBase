package com.zoewave.ashbike.model.bike

/** Rides are always stored in metric; this only changes how numbers are shown. */
enum class UnitSystem(
    val distanceLabel: String,
    val speedLabel: String,
    val elevationLabel: String,
    private val perKilometer: Float,
    private val perMeterOfClimb: Float
) {
    METRIC("km", "km/h", "m", 1f, 1f),
    IMPERIAL("mi", "mph", "ft", 0.6213712f, 3.28084f);

    fun distance(meters: Float): Float = meters / 1000f * perKilometer

    fun speed(kmh: Float): Float = kmh * perKilometer

    fun elevation(meters: Float): Float = meters * perMeterOfClimb

    companion object {
        /** The phone stores "Imperial (English)" and the watch stores "Imperial". */
        fun fromSetting(value: String): UnitSystem =
            if (value.startsWith("Imperial")) IMPERIAL else METRIC
    }
}
