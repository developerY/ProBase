package com.seacatz.core.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.seacatz.core.database.entity.CachedSnapshotEntity
import com.seacatz.core.database.entity.ChecklistItemEntity
import com.seacatz.core.database.entity.SavedLocationEntity
import com.seacatz.core.database.entity.TripPlanEntity
import com.seacatz.core.database.entity.UserPreferencesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {
    @Query("SELECT * FROM saved_locations ORDER BY isFavorite DESC, isVerified DESC, id ASC")
    fun observeAll(): Flow<List<SavedLocationEntity>>

    @Query("SELECT * FROM saved_locations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedLocationEntity?

    @Query("SELECT COUNT(*) FROM saved_locations")
    suspend fun count(): Int

    @Query("SELECT * FROM saved_locations")
    suspend fun getAll(): List<SavedLocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedLocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SavedLocationEntity>)

    @Query("DELETE FROM saved_locations WHERE id = :id AND isVerified = 0")
    suspend fun deleteUserPin(id: String)
}

@Dao
interface SnapshotCacheDao {
    @Query("SELECT * FROM cached_snapshots WHERE locationId = :locationId LIMIT 1")
    fun observeByLocationId(locationId: String): Flow<CachedSnapshotEntity?>

    @Query("SELECT * FROM cached_snapshots WHERE locationId = :locationId LIMIT 1")
    suspend fun getByLocationId(locationId: String): CachedSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedSnapshotEntity)

    @Query("DELETE FROM cached_snapshots")
    suspend fun clearAll()
}

@Dao
interface SafetyDao {
    @Query("SELECT * FROM prep_checklist_items WHERE activityName = :activityName")
    fun observeChecklist(activityName: String): Flow<List<ChecklistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklistItem(item: ChecklistItemEntity)

    @Query("SELECT * FROM trip_plans WHERE isActive = 1 ORDER BY createdAtEpochMs DESC LIMIT 1")
    fun observeActiveTripPlan(): Flow<TripPlanEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTripPlan(plan: TripPlanEntity)

    @Query("UPDATE trip_plans SET isActive = 0")
    suspend fun deactivateAllTripPlans()
}

@Dao
interface PreferencesDao {
    @Query("SELECT * FROM user_preferences WHERE id = 0 LIMIT 1")
    fun observe(): Flow<UserPreferencesEntity?>

    @Query("SELECT * FROM user_preferences WHERE id = 0 LIMIT 1")
    suspend fun get(): UserPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserPreferencesEntity)
}
