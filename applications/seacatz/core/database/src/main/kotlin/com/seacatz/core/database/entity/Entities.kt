package com.seacatz.core.database.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "saved_locations")
data class SavedLocationEntity(
    @PrimaryKey val id: String,
    val locationJson: String,
    val isFavorite: Boolean,
    val isVerified: Boolean,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "cached_snapshots")
data class CachedSnapshotEntity(
    @PrimaryKey val locationId: String,
    val snapshotJson: String,
    val retrievedAtEpochMs: Long,
)

@Entity(tableName = "prep_checklist_items", primaryKeys = ["activityName", "itemLabel"])
data class ChecklistItemEntity(
    val activityName: String,
    val itemLabel: String,
    val checked: Boolean,
)

@Entity(tableName = "trip_plans")
data class TripPlanEntity(
    @PrimaryKey val id: String,
    val planJson: String,
    val isActive: Boolean,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val id: Int = 0,
    val preferencesJson: String,
)
