package com.zoewave.probase.goswift.data.sync

import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.android.gms.wearable.DataMap
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.PreferencesRepositoryImpl
import com.zoewave.probase.goswift.database.MealLogDao
import com.zoewave.probase.goswift.database.MealLogEntity
import com.zoewave.probase.goswift.database.ShotDao
import com.zoewave.probase.goswift.database.ShotEntity
import com.zoewave.probase.goswift.database.WaterLogDao
import com.zoewave.probase.goswift.database.WaterLogEntity
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneSnapshotTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val now = Instant.parse("2026-12-25T18:00:00Z")
    private val context = mockk<Context>()
    private val shot = WatchLog.Caffeine("c1", now.toEpochMilli(), "Espresso", 63)
    private val water = WatchLog.Water("w1", now.toEpochMilli(), 0.25)
    private val meal = WatchLog.Meal("m1", now.toEpochMilli(), "Oatmeal", 350.0)
    private val snapshot = PhoneSnapshot(listOf(shot, water, meal), 245.0, 6.0, 40.0, 2050, MeasurementUnitSystem.IMPERIAL, false)

    @Test
    fun `snapshot survives the trip through a DataMap and incomplete ones are rejected`() {
        val dataMap = DataMap().also(snapshot::writeTo)

        assertThat(PhoneSnapshot.readFrom(dataMap)).isEqualTo(snapshot)
        assertThat(PhoneSnapshot.readFrom(DataMap())).isNull()

        // A phone on an older version does not send units or haptics
        dataMap.remove("unitSystem")
        dataMap.remove("hapticsEnabled")
        assertThat(PhoneSnapshot.readFrom(dataMap))
            .isEqualTo(snapshot.copy(unitSystem = MeasurementUnitSystem.METRIC, hapticsEnabled = true))
    }

    @Test
    fun `phone publishes recent logs and settings but not planned or expired doses`() = runTest {
        val device = Device(this)
        device.preferences.setDailyLimitMg(245.0)
        device.shots.insertShot(ShotEntity("recent", 63, now.toEpochMilli(), "Espresso"))
        device.shots.insertShot(ShotEntity("planned", 63, now.toEpochMilli(), "Later", isPlanned = true))
        device.shots.insertShot(ShotEntity("old", 63, now.minus(Duration.ofDays(8)).toEpochMilli(), "Old"))
        device.water.insert(WaterLogEntity("w1", 0.25, now.toEpochMilli()))
        device.meals.insert(MealLogEntity("m1", "x".repeat(500), 350.0, now.toEpochMilli()))

        val built = PhoneSnapshotPublisher(
            context, device.shots, device.water, device.meals, device.preferences
        ).buildSnapshot(now)

        assertThat(built.logs.map { it.id }).containsExactly("recent", "w1", "m1")
        assertThat(built.logs.filterIsInstance<WatchLog.Meal>().single().name).hasLength(60)
        assertThat(built.dailyLimitMg).isEqualTo(245.0)
    }

    @Test
    fun `watch mirrors phone logs and settings without duplicates`() = runTest {
        val device = Device(this)

        device.receiver.apply(snapshot)
        device.receiver.apply(snapshot)

        assertThat(device.logIds()).containsExactly("c1", "w1", "m1")
        assertThat(device.preferences.dailyLimitMg.first()).isEqualTo(245.0)
        assertThat(device.preferences.halfLifeHours.first()).isEqualTo(6.0)
        assertThat(device.preferences.sleepThresholdMg.first()).isEqualTo(40.0)
        assertThat(device.preferences.hydrationTargetMl.first()).isEqualTo(2050)
        assertThat(device.preferences.unitSystem.first()).isEqualTo(MeasurementUnitSystem.IMPERIAL)
        assertThat(device.preferences.hapticsEnabled.first()).isFalse()
    }

    @Test
    fun `logs deleted on the phone are deleted on the watch but undelivered watch logs are kept`() = runTest {
        val device = Device(this)
        device.receiver.apply(snapshot)
        device.water.insert(WaterLogEntity("not-yet-on-phone", 0.5, now.toEpochMilli()))

        device.receiver.apply(snapshot.copy(logs = listOf(shot)))
        assertThat(device.logIds()).containsExactly("c1", "not-yet-on-phone")

        device.receiver.apply(snapshot.copy(logs = emptyList())) // Delete All Local Logs on the phone
        assertThat(device.logIds()).containsExactly("not-yet-on-phone")
    }

    private inner class Device(testScope: TestScope) {
        private val storeScope = TestScope(UnconfinedTestDispatcher(testScope.testScheduler))
        val shots = FakeShotDao()
        val water = FakeWaterLogDao()
        val meals = FakeMealLogDao()
        val preferences = PreferencesRepositoryImpl(store("prefs"))
        val receiver = PhoneSnapshotReceiver(context, shots, water, meals, preferences, store("sync"))

        private fun store(name: String) = PreferenceDataStoreFactory.create(
            scope = storeScope,
            produceFile = { tempFolder.root.resolve("$name.preferences_pb") }
        )

        suspend fun logIds() = shots.getAllShots().first().map { it.id } +
            water.getBetween(0, Long.MAX_VALUE).map { it.id } +
            meals.getBetween(0, Long.MAX_VALUE).map { it.id }
    }

    private class FakeShotDao : ShotDao {
        private val rows = MutableStateFlow<List<ShotEntity>>(emptyList())
        override fun getAllShots() = rows
        override suspend fun insertShot(shot: ShotEntity) {
            rows.value = rows.value.filterNot { it.id == shot.id } + shot
        }
        override suspend fun deleteShot(id: String) { rows.value = rows.value.filterNot { it.id == id } }
        override suspend fun deleteAllShots() { rows.value = emptyList() }
    }

    private class FakeWaterLogDao : WaterLogDao {
        private val rows = MutableStateFlow<List<WaterLogEntity>>(emptyList())
        override suspend fun getBetween(startMillis: Long, endMillis: Long) =
            rows.value.filter { it.timestamp in startMillis..endMillis }
        override fun observeCount() = rows.map { it.size }
        override suspend fun insert(log: WaterLogEntity) {
            rows.value = rows.value.filterNot { it.id == log.id } + log
        }
        override suspend fun delete(id: String) { rows.value = rows.value.filterNot { it.id == id } }
        override suspend fun deleteAll() { rows.value = emptyList() }
    }

    private class FakeMealLogDao : MealLogDao {
        private val rows = MutableStateFlow<List<MealLogEntity>>(emptyList())
        override suspend fun getBetween(startMillis: Long, endMillis: Long) =
            rows.value.filter { it.timestamp in startMillis..endMillis }
        override fun observeCount() = rows.map { it.size }
        override suspend fun insert(log: MealLogEntity) {
            rows.value = rows.value.filterNot { it.id == log.id } + log
        }
        override suspend fun delete(id: String) { rows.value = rows.value.filterNot { it.id == id } }
        override suspend fun deleteAll() { rows.value = emptyList() }
    }
}
