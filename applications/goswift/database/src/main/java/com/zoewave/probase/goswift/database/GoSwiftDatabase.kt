package com.zoewave.probase.goswift.database

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * v1: caffeine `shots`.
 * v2: adds `water_logs` and `meal_logs`; the automatic migration keeps existing shots.
 */
@Database(
    entities = [ShotEntity::class, WaterLogEntity::class, MealLogEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)]
)
@Suppress("ROOM_MISSING_CONSTRUCTED_BY")
abstract class GoSwiftDatabase : RoomDatabase() {
    abstract fun shotDao(): ShotDao
    abstract fun waterLogDao(): WaterLogDao
    abstract fun mealLogDao(): MealLogDao
}
