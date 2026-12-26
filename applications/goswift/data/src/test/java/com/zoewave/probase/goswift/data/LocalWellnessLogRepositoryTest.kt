package com.zoewave.probase.goswift.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ReadRecordsResponse
import androidx.health.connect.client.units.Volume
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.sync.WatchLog
import com.zoewave.probase.goswift.data.sync.WatchLogSender
import com.zoewave.probase.goswift.database.MealLogDao
import com.zoewave.probase.goswift.database.MealLogEntity
import com.zoewave.probase.goswift.database.WaterLogDao
import com.zoewave.probase.goswift.database.WaterLogEntity
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.util.Optional

/** Water and meals must be kept with Health Connect missing or its permissions declined. */
class LocalWellnessLogRepositoryTest {

    private val now = Instant.parse("2026-12-25T18:00:00Z")
    private val start = now.minusSeconds(3_600)
    private val context = mockk<Context> { every { packageName } returns OWN_PACKAGE }
    private val waterDao = FakeWaterLogDao()
    private val mealDao = FakeMealLogDao()
    private val hydration = HydrationRepositoryImpl(context, waterDao, Optional.empty())
    private val nutrition = NutritionRepositoryImpl(context, mealDao, Optional.empty())

    @Before
    fun setup() {
        mockkObject(HealthConnectClient.Companion)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `water and meals persist when Health Connect is unavailable`() = runTest {
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_UNAVAILABLE

        hydration.addHydrationRecord(0.3, now)
        nutrition.addNutritionRecord("Oatmeal", 350.0, now)

        assertThat(hydration.getHydrationRecords(start, now).single().volume.inLiters).isEqualTo(0.3)
        assertThat(nutrition.getNutritionRecords(start, now).single().energy?.inKilocalories)
            .isWithin(0.001).of(350.0)
    }

    @Test
    fun `water and meals persist when Health Connect permissions are denied`() = runTest {
        val client = mockk<HealthConnectClient>()
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_AVAILABLE
        every { HealthConnectClient.getOrCreate(context) } returns client
        coEvery { client.insertRecords(any()) } throws SecurityException("Denied")
        coEvery { client.readRecords(any<ReadRecordsRequest<HydrationRecord>>()) } throws SecurityException("Denied")

        hydration.addHydrationRecord(0.5, now)
        nutrition.addNutritionRecord("Snack", 200.0, now)

        assertThat(hydration.getHydrationRecords(start, now)).hasSize(1)
        assertThat(nutrition.getNutritionRecords(start, now)).hasSize(1)
    }

    @Test
    fun `Health Connect copies of local logs are not double counted but other apps are included`() = runTest {
        waterDao.insert(WaterLogEntity("local-1", 0.25, now.toEpochMilli()))
        val client = mockk<HealthConnectClient>()
        val response = mockk<ReadRecordsResponse<HydrationRecord>>()
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_AVAILABLE
        every { HealthConnectClient.getOrCreate(context) } returns client
        every { response.records } returns listOf(
            hcRecord(OWN_PACKAGE, clientId = "local-1", liters = 0.25),
            hcRecord(OWN_PACKAGE, clientId = "deleted-locally", liters = 1.0),
            hcRecord(OWN_PACKAGE, clientId = null, liters = 0.1), // written before local storage existed
            hcRecord("com.other.app", clientId = "x", liters = 0.4)
        )
        coEvery { client.readRecords(any<ReadRecordsRequest<HydrationRecord>>()) } returns response

        val total = hydration.getHydrationRecords(start, now).sumOf { it.volume.inLiters }

        assertThat(total).isWithin(0.0001).of(0.75)
    }

    @Test
    fun `invalid amounts are ignored and oversized amounts stay readable`() = runTest {
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_UNAVAILABLE

        nutrition.addNutritionRecord("NaN", Double.NaN, now)
        nutrition.addNutritionRecord("Zero", 0.0, now)
        nutrition.addNutritionRecord("Typo", 9_999_999.0, now)

        assertThat(nutrition.getNutritionRecords(start, now).single().name).isEqualTo("Typo")
    }

    @Test
    fun `deleteAllLocalLogs clears water and meals`() = runTest {
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_UNAVAILABLE
        hydration.addHydrationRecord(0.3, now)
        nutrition.addNutritionRecord("Oatmeal", 350.0, now)

        hydration.deleteAllLocalLogs()
        nutrition.deleteAllLocalLogs()

        assertThat(hydration.observeLocalLogCount().first()).isEqualTo(0)
        assertThat(nutrition.observeLocalLogCount().first()).isEqualTo(0)
    }

    @Test
    fun `logs made on the watch are sent with the id they were stored under`() = runTest {
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_UNAVAILABLE
        val sent = mutableListOf<WatchLog>()
        val sender = Optional.of(WatchLogSender { sent += it })

        HydrationRepositoryImpl(context, waterDao, sender).addHydrationRecord(0.25, now)
        NutritionRepositoryImpl(context, mealDao, sender).addNutritionRecord("Quick Snack", 200.0, now)

        val waterId = waterDao.getBetween(0, Long.MAX_VALUE).single().id
        val mealId = mealDao.getBetween(0, Long.MAX_VALUE).single().id
        assertThat(sent).containsExactly(
            WatchLog.Water(waterId, now.toEpochMilli(), 0.25),
            WatchLog.Meal(mealId, now.toEpochMilli(), "Quick Snack", 200.0)
        ).inOrder()
    }

    @Test
    fun `a watch log delivered twice is stored once and keeps its original time`() = runTest {
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_UNAVAILABLE
        val log = WatchLog.Water("watch-1", now.minusSeconds(600).toEpochMilli(), 0.5)

        hydration.importWatchLog(log)
        hydration.importWatchLog(log)

        val record = hydration.getHydrationRecords(start, now).single()
        assertThat(record.startTime).isEqualTo(now.minusSeconds(600))
    }

    private fun hcRecord(origin: String, clientId: String?, liters: Double) = mockk<HydrationRecord> {
        every { volume } returns Volume.liters(liters)
        every { metadata } returns mockk<Metadata> {
            every { clientRecordId } returns clientId
            every { dataOrigin } returns DataOrigin(origin)
        }
    }

    private class FakeWaterLogDao : WaterLogDao {
        private val logs = MutableStateFlow<List<WaterLogEntity>>(emptyList())
        override suspend fun getBetween(startMillis: Long, endMillis: Long) =
            logs.value.filter { it.timestamp in startMillis..endMillis }
        override fun observeCount() = logs.map { it.size }
        override suspend fun insert(log: WaterLogEntity) { logs.value = logs.value.filterNot { it.id == log.id } + log }
        override suspend fun delete(id: String) { logs.value = logs.value.filterNot { it.id == id } }
        override suspend fun deleteAll() { logs.value = emptyList() }
    }

    private class FakeMealLogDao : MealLogDao {
        private val logs = MutableStateFlow<List<MealLogEntity>>(emptyList())
        override suspend fun getBetween(startMillis: Long, endMillis: Long) =
            logs.value.filter { it.timestamp in startMillis..endMillis }
        override fun observeCount() = logs.map { it.size }
        override suspend fun insert(log: MealLogEntity) { logs.value = logs.value.filterNot { it.id == log.id } + log }
        override suspend fun delete(id: String) { logs.value = logs.value.filterNot { it.id == id } }
        override suspend fun deleteAll() { logs.value = emptyList() }
    }

    private companion object {
        const val OWN_PACKAGE = "com.zoewave.probase.goswift"
    }
}
