package com.zoewave.probase.seacatz.mobile.ui.state

import com.seacatz.brain.ActivityRuleBook
import com.seacatz.brain.SeaCatzBrain
import com.seacatz.core.domain.model.ActivityAssessmentState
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
import com.seacatz.core.domain.repository.ScreenLoadState
import com.seacatz.core.domain.repository.ThemeMode
import com.seacatz.core.domain.repository.TripPlan
import com.seacatz.core.domain.repository.UserPreferences
import com.seacatz.data.seed.CoastalBaselineCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SeaCatzViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `switching sport updates BrainReport deterministically and offline refresh marks OFFLINE`() = runTest(testDispatcher) {
        val fakeOcean = FakeOceanRepository()
        val fakeLocs = FakeLocationRepository()
        val fakeSafety = FakeSafetyRepository()
        val fakePrefs = FakePreferencesRepository()

        val vm = SeaCatzViewModel(
            oceanRepository = fakeOcean,
            locationRepository = fakeLocs,
            safetyRepository = fakeSafety,
            preferencesRepository = fakePrefs,
            brain = SeaCatzBrain(ActivityRuleBook.tarifaPilot()),
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }

        advanceUntilIdle()
        assertEquals(ScreenLoadState.CONTENT, vm.uiState.value.loadState)
        assertEquals(ActivityAssessmentState.FAVORABLE, vm.uiState.value.brainReport?.assessmentState)

        // Switch to Parawing -> RULES_NOT_CONFIGURED
        vm.selectActivity(ActivityType.PARAWING)
        advanceUntilIdle()
        assertEquals(ActivityAssessmentState.RULES_NOT_CONFIGURED, vm.uiState.value.brainReport?.assessmentState)

        // Switch to SUP -> UNFAVORABLE
        vm.selectActivity(ActivityType.PADDLEBOARDING_SUP)
        advanceUntilIdle()
        assertEquals(ActivityAssessmentState.UNFAVORABLE, vm.uiState.value.brainReport?.assessmentState)

        // Switch forecast horizon to 7 days
        vm.selectHorizon(ForecastHorizon.DAYS_7)
        advanceUntilIdle()
        assertEquals(ForecastHorizon.DAYS_7, vm.uiState.value.brainReport?.forecastResult?.horizon)

        // Simulate offline refresh failure -> cached offline state
        fakeOcean.failNextRefresh = true
        vm.refreshActiveLocation()
        advanceUntilIdle()
        assertEquals(ScreenLoadState.OFFLINE, vm.uiState.value.loadState)
        assertTrue(vm.uiState.value.statusBannerMessage?.contains("Offline") == true)

        collectJob.cancel()
    }

    private class FakeOceanRepository : OceanRepository {
        var failNextRefresh = false
        private val snapshots = MutableStateFlow(
            CoastalBaselineCatalog.defaultLocations.associate { loc ->
                loc.id to CoastalBaselineCatalog.baselineSnapshotFor(loc, System.currentTimeMillis())
            },
        )

        override fun observeSnapshot(locationId: String): Flow<OceanSnapshot?> =
            snapshots.map { it[locationId] }

        override suspend fun refreshSnapshot(location: CoastalLocation): Result<OceanSnapshot> {
            return if (failNextRefresh) {
                val cur = snapshots.value[location.id]!!
                snapshots.value = snapshots.value + (location.id to cur.copy(isCachedOffline = true))
                Result.failure(RuntimeException("Offline"))
            } else {
                val fresh = CoastalBaselineCatalog.baselineSnapshotFor(location, System.currentTimeMillis())
                snapshots.value = snapshots.value + (location.id to fresh)
                Result.success(fresh)
            }
        }

        override suspend fun clearCache() {}
    }

    private class FakeLocationRepository : LocationRepository {
        private val locs = MutableStateFlow(CoastalBaselineCatalog.defaultLocations)
        override fun observeLocations(): Flow<List<CoastalLocation>> = locs
        override suspend fun getLocation(id: String): CoastalLocation? = locs.value.firstOrNull { it.id == id }
        override suspend fun toggleFavorite(locationId: String) {
            locs.value = locs.value.map { if (it.id == locationId) it.copy(isFavorite = !it.isFavorite) else it }
        }

        override suspend fun saveUserPin(
            name: String,
            region: String,
            latitude: Double,
            longitude: Double,
            timezoneId: String,
            notes: String,
        ): CoastalLocation {
            val pin = CoastalLocation(
                id = "pin-1",
                name = name,
                region = region,
                country = "User Pin",
                latitude = latitude,
                longitude = longitude,
                timezoneId = timezoneId,
                locationType = LocationType.USER_PIN,
                isVerified = false,
            )
            locs.value = locs.value + pin
            return pin
        }

        override suspend fun deleteUserPin(locationId: String) {
            locs.value = locs.value.filterNot { it.id == locationId }
        }
    }

    private class FakeSafetyRepository : SafetyRepository {
        private val checklist = MutableStateFlow<Map<String, Boolean>>(emptyMap())
        private val trip = MutableStateFlow<TripPlan?>(null)
        override fun observeChecklist(activity: ActivityType): Flow<Map<String, Boolean>> = checklist
        override suspend fun toggleChecklistItem(activity: ActivityType, itemLabel: String, checked: Boolean) {
            checklist.value = checklist.value + (itemLabel to checked)
        }
        override fun observeActiveTripPlan(): Flow<TripPlan?> = trip
        override suspend fun saveTripPlan(plan: TripPlan) { trip.value = plan }
        override suspend fun clearTripPlan() { trip.value = null }
    }

    private class FakePreferencesRepository : PreferencesRepository {
        private val prefs = MutableStateFlow(UserPreferences(onboardingCompleted = true))
        override fun observePreferences(): Flow<UserPreferences> = prefs
        override suspend fun updateSelectedLocation(locationId: String) { prefs.value = prefs.value.copy(selectedLocationId = locationId) }
        override suspend fun updateSelectedActivity(activity: ActivityType) { prefs.value = prefs.value.copy(selectedActivity = activity) }
        override suspend fun updateUnitSystem(unitSystem: UnitSystem) { prefs.value = prefs.value.copy(unitSystem = unitSystem) }
        override suspend fun updateForecastHorizon(horizon: ForecastHorizon) { prefs.value = prefs.value.copy(forecastHorizon = horizon) }
        override suspend fun updateThemeMode(themeMode: ThemeMode) { prefs.value = prefs.value.copy(themeMode = themeMode) }
        override suspend fun setOnboardingCompleted(completed: Boolean) { prefs.value = prefs.value.copy(onboardingCompleted = completed) }
    }
}
