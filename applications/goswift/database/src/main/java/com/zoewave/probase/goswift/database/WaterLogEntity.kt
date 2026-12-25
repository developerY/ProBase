package com.zoewave.probase.goswift.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey val id: String,
    val volumeLiters: Double,
    val timestamp: Long
)
