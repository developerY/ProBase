package com.zoewave.probase.goswift.data.sync

import com.google.android.gms.wearable.DataMap

/** A log in the form exchanged between watch and phone through the Wear OS Data Layer. */
sealed interface WatchLog {
    val id: String
    val timestampMillis: Long

    data class Water(
        override val id: String,
        override val timestampMillis: Long,
        val volumeLiters: Double
    ) : WatchLog

    data class Meal(
        override val id: String,
        override val timestampMillis: Long,
        val name: String,
        val calories: Double
    ) : WatchLog

    data class Caffeine(
        override val id: String,
        override val timestampMillis: Long,
        val sourceName: String,
        val amountMg: Int
    ) : WatchLog

    /** One data item per log, so entries made offline queue up instead of replacing each other. */
    val path: String get() = "$PATH_PREFIX$id"

    fun writeTo(dataMap: DataMap) {
        dataMap.putString(KEY_ID, id)
        dataMap.putLong(KEY_TIMESTAMP, timestampMillis)
        when (this) {
            is Water -> {
                dataMap.putString(KEY_TYPE, TYPE_WATER)
                dataMap.putDouble(KEY_AMOUNT, volumeLiters)
            }
            is Meal -> {
                dataMap.putString(KEY_TYPE, TYPE_MEAL)
                dataMap.putString(KEY_NAME, name)
                dataMap.putDouble(KEY_AMOUNT, calories)
            }
            is Caffeine -> {
                dataMap.putString(KEY_TYPE, TYPE_CAFFEINE)
                dataMap.putString(KEY_NAME, sourceName)
                dataMap.putDouble(KEY_AMOUNT, amountMg.toDouble())
            }
        }
    }

    companion object {
        /** Must match the pathPrefix of WatchLogListenerService in the phone manifest. */
        const val PATH_PREFIX = "/goswift/log/"

        private const val KEY_ID = "id"
        private const val KEY_TIMESTAMP = "timestamp"
        private const val KEY_TYPE = "type"
        private const val KEY_AMOUNT = "amount"
        private const val KEY_NAME = "name"
        private const val TYPE_WATER = "water"
        private const val TYPE_MEAL = "meal"
        private const val TYPE_CAFFEINE = "caffeine"

        /** Returns null for an unknown type or missing fields, e.g. from a newer watch version. */
        fun readFrom(dataMap: DataMap): WatchLog? {
            val id = dataMap.getString(KEY_ID) ?: return null
            if (!dataMap.containsKey(KEY_TIMESTAMP) || !dataMap.containsKey(KEY_AMOUNT)) return null
            val timestamp = dataMap.getLong(KEY_TIMESTAMP)
            val amount = dataMap.getDouble(KEY_AMOUNT)
            return when (dataMap.getString(KEY_TYPE)) {
                TYPE_WATER -> Water(id, timestamp, amount)
                TYPE_MEAL -> Meal(id, timestamp, dataMap.getString(KEY_NAME) ?: "Meal", amount)
                TYPE_CAFFEINE -> Caffeine(id, timestamp, dataMap.getString(KEY_NAME) ?: "Watch", amount.toInt())
                else -> null
            }
        }
    }
}
