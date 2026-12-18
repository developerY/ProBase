package com.zoewave.probase.gotmind.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Delete
import com.zoewave.probase.gotmind.database.SavedSoundMixEntity
import com.zoewave.probase.gotmind.database.FavoriteExerciseEntity
import com.zoewave.probase.gotmind.database.SessionRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CalmDao {
    @Query("SELECT * FROM saved_sound_mixes")
    fun getAllSavedMixes(): Flow<List<SavedSoundMixEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMix(mix: SavedSoundMixEntity)

    @Query("DELETE FROM saved_sound_mixes WHERE mixKey = :mixKey")
    suspend fun deleteMix(mixKey: String)

    @Query("SELECT * FROM favorite_exercises")
    fun getAllFavorites(): Flow<List<FavoriteExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteExerciseEntity)

    @Query("DELETE FROM favorite_exercises WHERE id = :id")
    suspend fun deleteFavorite(id: String)

    @Query("SELECT * FROM session_records ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<SessionRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionRecordEntity)
}
