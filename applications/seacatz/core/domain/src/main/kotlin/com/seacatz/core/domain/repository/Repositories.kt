package com.seacatz.core.domain.repository

import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.ForecastHorizon
import com.seacatz.core.domain.model.OceanSnapshot
import com.seacatz.core.domain.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode(val displayName: String) {
    LIGHT("Light (Outdoor default)"),
    DARK("Dark (Pre-dawn / Night)"),
    SYSTEM("Follow system"),
}

@Serializable
data class UserPreferences(
    val selectedLocationId: String = "los-lances-norte",
    val selectedActivity: ActivityType = ActivityType.WING_FOILING,
    val unitSystem: UnitSystem = UnitSystem.NAUTICAL_METRIC,
    val forecastHorizon: ForecastHorizon = ForecastHorizon.HOURS_24,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val onboardingCompleted: Boolean = false,
)

@Serializable
data class TripPlan(
    val id: String,
    val locationId: String,
    val locationName: String,
    val activity: ActivityType,
    val plannedReturnTimeLabel: String,
    val buddyContactNote: String,
    val createdAtEpochMs: Long,
    val isActive: Boolean = true,
)

enum class ScreenLoadState {
    LOADING,
    CONTENT,
    PARTIAL,
    STALE,
    OFFLINE,
    ERROR,
    NO_LOCATION,
}

interface OceanRepository {
    fun observeSnapshot(locationId: String): Flow<OceanSnapshot?>
    suspend fun refreshSnapshot(location: CoastalLocation): Result<OceanSnapshot>
    suspend fun clearCache()
}

interface LocationRepository {
    fun observeLocations(): Flow<List<CoastalLocation>>
    suspend fun getLocation(id: String): CoastalLocation?
    suspend fun toggleFavorite(locationId: String)
    suspend fun saveUserPin(
        name: String,
        region: String,
        latitude: Double,
        longitude: Double,
        timezoneId: String,
        notes: String = "",
    ): CoastalLocation
    suspend fun deleteUserPin(locationId: String)
}

interface SafetyRepository {
    fun observeChecklist(activity: ActivityType): Flow<Map<String, Boolean>>
    suspend fun toggleChecklistItem(activity: ActivityType, itemLabel: String, checked: Boolean)
    fun observeActiveTripPlan(): Flow<TripPlan?>
    suspend fun saveTripPlan(plan: TripPlan)
    suspend fun clearTripPlan()
}

interface PreferencesRepository {
    fun observePreferences(): Flow<UserPreferences>
    suspend fun updateSelectedLocation(locationId: String)
    suspend fun updateSelectedActivity(activity: ActivityType)
    suspend fun updateUnitSystem(unitSystem: UnitSystem)
    suspend fun updateForecastHorizon(horizon: ForecastHorizon)
    suspend fun updateThemeMode(themeMode: ThemeMode)
    suspend fun setOnboardingCompleted(completed: Boolean)
}
