package com.zoewave.probase.goswift.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MealLogDao {
    @Query("SELECT * FROM meal_logs WHERE timestamp BETWEEN :startMillis AND :endMillis ORDER BY timestamp DESC")
    suspend fun getBetween(startMillis: Long, endMillis: Long): List<MealLogEntity>

    @Query("SELECT COUNT(*) FROM meal_logs")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: MealLogEntity)

    @Query("DELETE FROM meal_logs WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM meal_logs")
    suspend fun deleteAll()
}
