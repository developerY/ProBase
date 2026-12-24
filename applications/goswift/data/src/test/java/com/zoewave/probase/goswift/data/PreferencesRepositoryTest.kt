package com.zoewave.probase.goswift.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `default values match safe general wellness baseline`() = runTest {
        val dataStoreScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { tempFolder.newFile("defaults.preferences_pb") }
        )
        val repository = PreferencesRepositoryImpl(dataStore)

        assertThat(repository.dailyLimitMg.first()).isEqualTo(400.0)
        assertThat(repository.halfLifeHours.first()).isEqualTo(5.0)
        assertThat(repository.sleepThresholdMg.first()).isEqualTo(50.0)
        assertThat(repository.microdoseQuantumMg.first()).isEqualTo(15.0)
        assertThat(repository.hydrationTargetMl.first()).isEqualTo(2400)
        assertThat(repository.unitSystem.first()).isEqualTo(MeasurementUnitSystem.METRIC)
        assertThat(repository.calculatorProfile.first().ageYears).isNull()
        assertThat(repository.aiAdvisoryEnabled.first()).isTrue()
        assertThat(repository.cloudAiConsentGranted.first()).isFalse()
        assertThat(repository.disclaimerAccepted.first()).isFalse()
    }

    @Test
    fun `PK parameters and disclaimer acceptance persist and clamp out-of-range values`() = runTest {
        val dataStoreScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { tempFolder.newFile("pk.preferences_pb") }
        )
        val repository = PreferencesRepositoryImpl(dataStore)

        repository.setDailyLimitMg(250.0)
        repository.setHalfLifeHours(6.5)
        repository.setSleepThresholdMg(35.0)
        repository.setHydrationTargetMl(2800)
        repository.setDisclaimerAccepted(true)

        assertThat(repository.dailyLimitMg.first()).isEqualTo(250.0)
        assertThat(repository.halfLifeHours.first()).isEqualTo(6.5)
        assertThat(repository.sleepThresholdMg.first()).isEqualTo(35.0)
        assertThat(repository.hydrationTargetMl.first()).isEqualTo(2800)
        assertThat(repository.disclaimerAccepted.first()).isTrue()

        // Out-of-bounds clamping
        repository.setDailyLimitMg(5.0)
        repository.setHalfLifeHours(99.0)
        assertThat(repository.dailyLimitMg.first()).isEqualTo(50.0)
        assertThat(repository.halfLifeHours.first()).isEqualTo(15.0)
    }

    @Test
    fun `calculator profile and unit system persist and clear nullable fields cleanly`() = runTest {
        val dataStoreScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { tempFolder.newFile("profile.preferences_pb") }
        )
        val repository = PreferencesRepositoryImpl(dataStore)

        repository.setUnitSystem(MeasurementUnitSystem.IMPERIAL)
        repository.setAgeYears(17)
        repository.setWeightKg(62.5)
        repository.setHeightCm(172.0)

        assertThat(repository.unitSystem.first()).isEqualTo(MeasurementUnitSystem.IMPERIAL)
        val savedProfile = repository.calculatorProfile.first()
        assertThat(savedProfile.ageYears).isEqualTo(17)
        assertThat(savedProfile.weightKg).isWithin(0.01).of(62.5)
        assertThat(savedProfile.heightCm).isWithin(0.01).of(172.0)

        repository.setAgeYears(null)
        repository.setWeightKg(Double.NaN)
        assertThat(repository.calculatorProfile.first().ageYears).isNull()
        assertThat(repository.calculatorProfile.first().weightKg).isNull()
    }

    @Test
    fun `ThemeRepositoryImpl persists selected ThemeMode in PreferencesRepository`() = runTest {
        val dataStoreScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { tempFolder.newFile("theme.preferences_pb") }
        )
        val prefsRepo = PreferencesRepositoryImpl(dataStore)
        val themeRepo = ThemeRepositoryImpl(prefsRepo, dataStoreScope)

        themeRepo.setThemeMode(ThemeMode.LIGHT)
        testScheduler.advanceUntilIdle()

        assertThat(prefsRepo.themeMode.first()).isEqualTo(ThemeMode.LIGHT.name)
        assertThat(themeRepo.themeMode.first()).isEqualTo(ThemeMode.LIGHT)
    }
}
