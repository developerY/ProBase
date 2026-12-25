package com.zoewave.probase.goswift.data.sync

import com.google.android.gms.wearable.DataMap
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant

class WatchLogTest {
    private val water = WatchLog.Water(id = "w1", timestampMillis = 1_000L, volumeLiters = 0.25)
    private val meal = WatchLog.Meal(id = "m1", timestampMillis = 2_000L, name = "Quick Snack", calories = 200.0)

    private val caffeine = WatchLog.Caffeine(id = "c1", timestampMillis = 3_000L, sourceName = "Espresso 80mg", amountMg = 80)

    @Test
    fun `logs survive the trip through a DataMap`() {
        listOf(water, meal, caffeine).forEach { log ->
            val dataMap = DataMap().also(log::writeTo)
            assertThat(WatchLog.readFrom(DataMap().apply { putAll(dataMap) })).isEqualTo(log)
        }
    }

    @Test
    fun `each log gets its own path so offline logs do not overwrite each other`() {
        assertThat(water.path).isEqualTo("/goswift/log/w1")
        assertThat(meal.path).isNotEqualTo(water.path)
    }

    @Test
    fun `unknown or incomplete data is ignored`() {
        assertThat(WatchLog.readFrom(DataMap())).isNull()
        val unknown = DataMap().also(water::writeTo).apply { putString("type", "future") }
        assertThat(WatchLog.readFrom(unknown)).isNull()
    }

    @Test
    fun `receiver saves each log type to its repository`() = runTest {
        val hydration = mockk<HydrationRepository>(relaxed = true)
        val nutrition = mockk<NutritionRepository>(relaxed = true)
        val shots = mockk<ShotRepository>(relaxed = true)
        val receiver = WatchLogReceiver(mockk(), hydration, nutrition, shots)

        receiver.save(water)
        receiver.save(meal)
        receiver.save(caffeine)

        coVerify(exactly = 1) { hydration.importWatchLog(water) }
        coVerify(exactly = 1) { nutrition.importWatchLog(meal) }
        coVerify(exactly = 1) {
            shots.addShot(CaffeineShot(id = "c1", mg = 80, timestamp = 3_000L, sourceName = "Espresso 80mg"))
        }
        coVerify(exactly = 1) {
            nutrition.addCaffeineRecord(80.0, "Espresso 80mg", Instant.ofEpochMilli(3_000L), "c1")
        }
    }
}
