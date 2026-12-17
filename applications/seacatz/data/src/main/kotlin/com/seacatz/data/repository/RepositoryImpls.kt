package com.seacatz.data.repository

import com.seacatz.core.database.dao.LocationDao
import com.seacatz.core.database.dao.PreferencesDao
import com.seacatz.core.database.dao.SafetyDao
import com.seacatz.core.database.dao.SnapshotCacheDao
import com.seacatz.core.database.entity.CachedSnapshotEntity
import com.seacatz.core.database.entity.ChecklistItemEntity
import com.seacatz.core.database.entity.SavedLocationEntity
import com.seacatz.core.database.entity.TripPlanEntity
import com.seacatz.core.database.entity.UserPreferencesEntity
import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.ForecastHorizon
import com.seacatz.core.domain.model.LocationType
import com.seacatz.core.domain.model.OceanSnapshot
import com.seacatz.core.domain.model.UnitSystem
import com.seacatz.core.domain.repository.LocationRepository
import com.seacatz.core.domain.repository.OceanRepository
import com.seacatz.core.domain.repository.PreferencesRepository
import com.seacatz.core.domain.repository.SafetyRepository
import com.seacatz.core.domain.repository.ThemeMode
import com.seacatz.core.domain.repository.TripPlan
import com.seacatz.core.domain.repository.UserPreferences
import com.seacatz.core.network.adapter.OpenMeteoProviderAdapter
import com.seacatz.data.seed.CoastalBaselineCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val dataJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Singleton
class OceanRepositoryImpl @Inject constructor(
    private val snapshotCacheDao: SnapshotCacheDao,
    private val locationDao: LocationDao,
    private val openMeteoAdapter: OpenMeteoProviderAdapter,
) : OceanRepository {

    override fun observeSnapshot(locationId: String): Flow<OceanSnapshot?> {
        return snapshotCacheDao.observeByLocationId(locationId).map { entity ->
            if (entity != null) {
                runCatching { dataJson.decodeFromString<OceanSnapshot>(entity.snapshotJson) }.getOrNull()
            } else {
                val loc = locationDao.getById(locationId)?.let {
                    runCatching { dataJson.decodeFromString<CoastalLocation>(it.locationJson) }.getOrNull()
                } ?: CoastalBaselineCatalog.defaultLocations.firstOrNull { it.id == locationId }
                    ?: CoastalBaselineCatalog.defaultLocations.first()

                val seeded = CoastalBaselineCatalog.baselineSnapshotFor(loc, System.currentTimeMillis())
                snapshotCacheDao.upsert(
                    CachedSnapshotEntity(
                        locationId = loc.id,
                        snapshotJson = dataJson.encodeToString(seeded),
                        retrievedAtEpochMs = seeded.retrievedAtEpochMs,
                    ),
                )
                seeded
            }
        }
    }

    override suspend fun refreshSnapshot(location: CoastalLocation): Result<OceanSnapshot> {
        val now = System.currentTimeMillis()
        val feedAvailable = false; val regionalWarnings = emptyList<com.seacatz.core.domain.model.MarineWarning>()
        val liveResult = openMeteoAdapter.fetchOceanSnapshot(
            location = location,
            nowEpochMs = now,
            regionalWarnings = regionalWarnings,
            warningFeedAvailable = feedAvailable,
            warningFeedIssuer = if (location.country == "Spain") "AEMET Coastal" else null,
        )

        return liveResult.fold(
            onSuccess = { snapshot ->
                snapshotCacheDao.upsert(
                    CachedSnapshotEntity(
                        locationId = location.id,
                        snapshotJson = dataJson.encodeToString(snapshot),
                        retrievedAtEpochMs = snapshot.retrievedAtEpochMs,
                    ),
                )
                Result.success(snapshot)
            },
            onFailure = { error ->
                // Resilient offline fallback: return cached snapshot clearly flagged as cached/offline
                val cachedEntity = snapshotCacheDao.getByLocationId(location.id)
                val cached = cachedEntity?.let {
                    runCatching { dataJson.decodeFromString<OceanSnapshot>(it.snapshotJson) }.getOrNull()
                } ?: CoastalBaselineCatalog.baselineSnapshotFor(location, now)

                val offlineMarked = cached.copy(isCachedOffline = true)
                snapshotCacheDao.upsert(
                    CachedSnapshotEntity(
                        locationId = location.id,
                        snapshotJson = dataJson.encodeToString(offlineMarked),
                        retrievedAtEpochMs = offlineMarked.retrievedAtEpochMs,
                    ),
                )
                Result.failure(error)
            },
        )
    }

    override suspend fun clearCache() {
        snapshotCacheDao.clearAll()
    }
}

@Singleton
class LocationRepositoryImpl @Inject constructor(
    private val locationDao: LocationDao,
) : LocationRepository {

    private suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        val existingIds = locationDao.getAll().map { it.id }.toSet()
        val missingDefaults = CoastalBaselineCatalog.defaultLocations.filter { it.id !in existingIds }
        if (missingDefaults.isNotEmpty()) {
            val entities = missingDefaults.map { loc ->
                SavedLocationEntity(
                    id = loc.id,
                    locationJson = dataJson.encodeToString(loc),
                    isFavorite = loc.isFavorite,
                    isVerified = loc.isVerified,
                    updatedAtEpochMs = now,
                )
            }
            locationDao.upsertAll(entities)
        }
    }

    override fun observeLocations(): Flow<List<CoastalLocation>> {
        return locationDao.observeAll()
            .onStart { ensureSeeded() }
            .map { entities ->
                entities.mapNotNull { e ->
                    runCatching { dataJson.decodeFromString<CoastalLocation>(e.locationJson) }.getOrNull()
                }
            }
    }

    override suspend fun getLocation(id: String): CoastalLocation? {
        ensureSeeded()
        val entity = locationDao.getById(id) ?: return null
        return runCatching { dataJson.decodeFromString<CoastalLocation>(entity.locationJson) }.getOrNull()
    }

    override suspend fun toggleFavorite(locationId: String) {
        val current = getLocation(locationId) ?: return
        val updated = current.copy(isFavorite = !current.isFavorite)
        locationDao.upsert(
            SavedLocationEntity(
                id = updated.id,
                locationJson = dataJson.encodeToString(updated),
                isFavorite = updated.isFavorite,
                isVerified = updated.isVerified,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun saveUserPin(
        name: String,
        region: String,
        latitude: Double,
        longitude: Double,
        timezoneId: String,
        notes: String,
    ): CoastalLocation {
        val id = "user-pin-${UUID.randomUUID().toString().take(8)}"
        val pin = CoastalLocation(
            id = id,
            name = name.trim().ifBlank { "Custom Pin" },
            region = region.trim().ifBlank { "Custom Coast" },
            country = "User Pin",
            latitude = latitude,
            longitude = longitude,
            timezoneId = timezoneId,
            locationType = LocationType.USER_PIN,
            isVerified = false,
            isFavorite = true,
            supportedActivities = ActivityType.entries,
            accessNotes = "Unverified user pin. A saved pin does not confirm public access, legal launch rights, or local hazard clearance.",
            localHazards = listOf(
                "Unverified custom pin — inspect local hazards, access rules, and official marine warnings directly.",
            ),
            userNotes = notes,
            gridResolutionLabel = "Modeled 0.08° grid",
        )
        locationDao.upsert(
            SavedLocationEntity(
                id = pin.id,
                locationJson = dataJson.encodeToString(pin),
                isFavorite = pin.isFavorite,
                isVerified = false,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
        return pin
    }

    override suspend fun deleteUserPin(locationId: String) {
        locationDao.deleteUserPin(locationId)
    }
}

@Singleton
class SafetyRepositoryImpl @Inject constructor(
    private val safetyDao: SafetyDao,
) : SafetyRepository {

    override fun observeChecklist(activity: ActivityType): Flow<Map<String, Boolean>> {
        return safetyDao.observeChecklist(activity.name).map { items ->
            val savedMap = items.associate { it.itemLabel to it.checked }
            val defaults = activity.defaultPrepChecklist()
            defaults.mapIndexed { index, label ->
                // Default first two items checked on Wing Foiling to mirror the Stitch safety design on first run
                val defaultChecked = false
                label to (savedMap[label] ?: defaultChecked)
            }.toMap()
        }
    }

    override suspend fun toggleChecklistItem(activity: ActivityType, itemLabel: String, checked: Boolean) {
        safetyDao.upsertChecklistItem(
            ChecklistItemEntity(
                activityName = activity.name,
                itemLabel = itemLabel,
                checked = checked,
            ),
        )
    }

    override fun observeActiveTripPlan(): Flow<TripPlan?> {
        return safetyDao.observeActiveTripPlan().map { entity ->
            entity?.let { runCatching { dataJson.decodeFromString<TripPlan>(it.planJson) }.getOrNull() }
        }
    }

    override suspend fun saveTripPlan(plan: TripPlan) {
        safetyDao.deactivateAllTripPlans()
        safetyDao.upsertTripPlan(
            TripPlanEntity(
                id = plan.id,
                planJson = dataJson.encodeToString(plan),
                isActive = true,
                createdAtEpochMs = plan.createdAtEpochMs,
            ),
        )
    }

    override suspend fun clearTripPlan() {
        safetyDao.deactivateAllTripPlans()
    }
}

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val preferencesDao: PreferencesDao,
) : PreferencesRepository {

    override fun observePreferences(): Flow<UserPreferences> {
        return preferencesDao.observe().map { entity ->
            entity?.let {
                runCatching { dataJson.decodeFromString<UserPreferences>(it.preferencesJson) }.getOrNull()
            } ?: UserPreferences()
        }
    }

    private suspend fun update(transform: (UserPreferences) -> UserPreferences) {
        val current = preferencesDao.get()?.let {
            runCatching { dataJson.decodeFromString<UserPreferences>(it.preferencesJson) }.getOrNull()
        } ?: UserPreferences()
        val updated = transform(current)
        preferencesDao.upsert(
            UserPreferencesEntity(
                id = 0,
                preferencesJson = dataJson.encodeToString(updated),
            ),
        )
    }

    override suspend fun updateSelectedLocation(locationId: String) = update {
        it.copy(selectedLocationId = locationId)
    }

    override suspend fun updateSelectedActivity(activity: ActivityType) = update {
        it.copy(selectedActivity = activity)
    }

    override suspend fun updateUnitSystem(unitSystem: UnitSystem) = update {
        it.copy(unitSystem = unitSystem)
    }

    override suspend fun updateForecastHorizon(horizon: ForecastHorizon) = update {
        it.copy(forecastHorizon = horizon)
    }

    override suspend fun updateThemeMode(themeMode: ThemeMode) = update {
        it.copy(themeMode = themeMode)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) = update {
        it.copy(onboardingCompleted = completed)
    }
}
