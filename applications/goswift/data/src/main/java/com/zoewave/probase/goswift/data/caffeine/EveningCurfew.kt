package com.zoewave.probase.goswift.data.caffeine

import java.time.LocalTime
import java.time.ZoneId

/** The Evening Curfew setting: finds drinks that keep caffeine above the sleep threshold at night. */
object EveningCurfew {
    val START: LocalTime = LocalTime.of(22, 0)
    const val START_LABEL = "10 PM"

    /** A drink adding less than this is not marked when the earlier drinks already break the curfew. */
    private const val MIN_ADDED_MG = 5.0

    /**
     * Estimated mg left at [START] on the drink's day (or right after the drink, if later), counting
     * the drink and everything before it. Null when that is within the sleep threshold, or when it
     * would be over anyway and this drink hardly adds to it.
     */
    fun mgOverThreshold(
        drink: CaffeineIntakeRecord,
        records: List<CaffeineIntakeRecord>,
        config: PharmacokineticConfig,
        zoneId: ZoneId,
        engine: CaffeineDecayEngine
    ): Double? {
        val curfewStart = drink.timestamp.atZone(zoneId).toLocalDate().atTime(START).atZone(zoneId).toInstant()
        val evaluationTime = maxOf(curfewStart, drink.timestamp)
        fun mgLeft(drinks: List<CaffeineIntakeRecord>) =
            engine.calculateRemainingMg(drinks, evaluationTime, config, includePlanned = drink.isPlanned)

        val earlier = records.filter { it.id != drink.id && !it.timestamp.isAfter(drink.timestamp) }
        val withDrink = mgLeft(earlier + drink)
        val withoutDrink = mgLeft(earlier)
        val hardlyAdds = withoutDrink > config.sleepThresholdMg && withDrink - withoutDrink < MIN_ADDED_MG
        return withDrink.takeIf { it > config.sleepThresholdMg && !hardlyAdds }
    }
}
