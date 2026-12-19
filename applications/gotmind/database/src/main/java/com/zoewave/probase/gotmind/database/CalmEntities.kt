package com.zoewave.probase.gotmind.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import java.util.UUID

@Entity(tableName = "saved_sound_mixes")
data class SavedSoundMixEntity(
    @PrimaryKey val mixKey: String,
    val soundIdsCsv: String,
    val displayTitle: String
)

@Entity(tableName = "favorite_exercises")
data class FavoriteExerciseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val iconType: String
)

@Entity(tableName = "session_records")
data class SessionRecordEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val durationMinutes: Int,
    val timestamp: Long = System.currentTimeMillis()
)
