package com.zoewave.probase.goswift.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.zoewave.probase.goswift.model.CaffeineShot

@Entity(tableName = "shots")
data class ShotEntity(
    @PrimaryKey val id: String,
    val mg: Int,
    val timestamp: Long,
    val sourceName: String = "Quick Log",
    val isPlanned: Boolean = false
)

fun ShotEntity.asExternalModel() = CaffeineShot(
    id = id,
    mg = mg,
    timestamp = timestamp,
    sourceName = sourceName,
    isPlanned = isPlanned
)

fun CaffeineShot.asEntity() = ShotEntity(
    id = id,
    mg = mg,
    timestamp = timestamp,
    sourceName = sourceName,
    isPlanned = isPlanned
)
