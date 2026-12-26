package com.zoewave.probase.goswift.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "meal_logs")
data class MealLogEntity(
    @PrimaryKey val id: String,
    val name: String,
    val calories: Double,
    val timestamp: Long
)
