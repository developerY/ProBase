package com.zoewave.probase.goswift.data.sync

import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import com.google.android.gms.wearable.DataMap

/**
 * What the phone shares with the watch: recent GoSwift logs and the settings the watch uses.
 * Health Connect data and the body profile (age, weight, height) must never be added here.
 */
data class PhoneSnapshot(
    val logs: List<WatchLog>,
    val dailyLimitMg: Double,
    val halfLifeHours: Double,
    val sleepThresholdMg: Double,
    val hydrationTargetMl: Int,
    val unitSystem: MeasurementUnitSystem = MeasurementUnitSystem.METRIC,
    val hapticsEnabled: Boolean = true
) {
    fun writeTo(dataMap: DataMap) {
        dataMap.putDataMapArrayList(KEY_LOGS, ArrayList(logs.map { log -> DataMap().also(log::writeTo) }))
        dataMap.putDouble(KEY_DAILY_LIMIT, dailyLimitMg)
        dataMap.putDouble(KEY_HALF_LIFE, halfLifeHours)
        dataMap.putDouble(KEY_SLEEP_THRESHOLD, sleepThresholdMg)
        dataMap.putInt(KEY_HYDRATION_TARGET, hydrationTargetMl)
        dataMap.putString(KEY_UNIT_SYSTEM, unitSystem.name)
        dataMap.putBoolean(KEY_HAPTICS, hapticsEnabled)
    }

    companion object {
        /** Must match the pathPrefix of PhoneSnapshotListenerService in the watch manifest. */
        const val PATH = "/goswift/state"

        private const val KEY_LOGS = "logs"
        private const val KEY_DAILY_LIMIT = "dailyLimitMg"
        private const val KEY_HALF_LIFE = "halfLifeHours"
        private const val KEY_SLEEP_THRESHOLD = "sleepThresholdMg"
        private const val KEY_HYDRATION_TARGET = "hydrationTargetMl"
        private const val KEY_UNIT_SYSTEM = "unitSystem"
        private const val KEY_HAPTICS = "hapticsEnabled"

        // Units and haptics are left out: a phone on an older version does not send them
        private val REQUIRED_KEYS =
            listOf(KEY_LOGS, KEY_DAILY_LIMIT, KEY_HALF_LIFE, KEY_SLEEP_THRESHOLD, KEY_HYDRATION_TARGET)

        /** Returns null when incomplete, so a bad snapshot can never wipe logs or settings. */
        fun readFrom(dataMap: DataMap): PhoneSnapshot? {
            if (REQUIRED_KEYS.any { !dataMap.containsKey(it) }) return null
            return PhoneSnapshot(
                logs = dataMap.getDataMapArrayList(KEY_LOGS).orEmpty().mapNotNull(WatchLog::readFrom),
                dailyLimitMg = dataMap.getDouble(KEY_DAILY_LIMIT),
                halfLifeHours = dataMap.getDouble(KEY_HALF_LIFE),
                sleepThresholdMg = dataMap.getDouble(KEY_SLEEP_THRESHOLD),
                hydrationTargetMl = dataMap.getInt(KEY_HYDRATION_TARGET),
                unitSystem = MeasurementUnitSystem.entries
                    .find { it.name == dataMap.getString(KEY_UNIT_SYSTEM) } ?: MeasurementUnitSystem.METRIC,
                hapticsEnabled = dataMap.getBoolean(KEY_HAPTICS, true)
            )
        }
    }
}
