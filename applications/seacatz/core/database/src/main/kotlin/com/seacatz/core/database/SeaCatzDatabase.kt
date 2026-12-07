package com.seacatz.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.seacatz.core.database.dao.LocationDao
import com.seacatz.core.database.dao.PreferencesDao
import com.seacatz.core.database.dao.SafetyDao
import com.seacatz.core.database.dao.SnapshotCacheDao
import com.seacatz.core.database.entity.CachedSnapshotEntity
import com.seacatz.core.database.entity.ChecklistItemEntity
import com.seacatz.core.database.entity.SavedLocationEntity
import com.seacatz.core.database.entity.TripPlanEntity
import com.seacatz.core.database.entity.UserPreferencesEntity

@Database(
    entities = [
        SavedLocationEntity::class,
        CachedSnapshotEntity::class,
        ChecklistItemEntity::class,
        TripPlanEntity::class,
        UserPreferencesEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SeaCatzDatabase : RoomDatabase() {
    abstract fun locationDao(): LocationDao
    abstract fun snapshotCacheDao(): SnapshotCacheDao
    abstract fun safetyDao(): SafetyDao
    abstract fun preferencesDao(): PreferencesDao
}
