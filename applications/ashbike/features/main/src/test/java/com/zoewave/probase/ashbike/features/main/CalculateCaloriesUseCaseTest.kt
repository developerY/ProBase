package com.zoewave.probase.ashbike.features.main

import com.zoewave.probase.ashbike.features.main.usecase.CalculateCaloriesUseCase
import com.zoewave.probase.ashbike.features.main.usecase.CalorieCounter
import com.zoewave.probase.ashbike.features.main.usecase.UserStats
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class CalculateCaloriesUseCaseTest {

    private val useCase = CalculateCaloriesUseCase()
    private val defaultUser = UserStats(heightCm = 175f, weightKg = 70f)

    @Test
    fun `emits zero for the very first tick (initialization)`() = runBlocking {
        val results = useCase(
            distanceKmFlow = flow { emit(0f) },
            currentSpeedKmhFlow = flow { emit(0f) },
            userStatsFlow = flow { emit(defaultUser) },
            clockMs = { 1000L }
        ).toList()

        assertEquals(2, results.size) // scan initial + first tick
        assertEquals(0f, results[1], 0.001f)
    }

    @Test
    fun `emits per-tick delta calories based on MET curve`() = runBlocking {
        var time = 1000L
        val results = useCase(
            distanceKmFlow = flow { emit(0f); delay(10); emit(10f) },
            currentSpeedKmhFlow = flow { emit(20f); delay(10); emit(20f) },
            userStatsFlow = flow { emit(defaultUser) },
            clockMs = { val t = time; time += 10000L; t } // 10 seconds elapsed on second tick
        ).toList()

        // MET (8.0) * weight (70kg) * deltaHours (10s / 3600s) = 1.5555 kcal
        assertEquals(0f, results[1], 0.001f) // Init tick
        assertEquals(1.555f, results[2], 0.001f) 
    }

    @Test
    fun `stoplight guard emits zero delta if speed is zero despite time passing`() = runBlocking {
        var time = 1000L
        val results = useCase(
            distanceKmFlow = flow { emit(0f); delay(10); emit(10f) },
            currentSpeedKmhFlow = flow { emit(0f); delay(10); emit(0f) },
            userStatsFlow = flow { emit(defaultUser) },
            clockMs = { val t = time; time += 10000L; t }
        ).toList()

        assertEquals(0f, results[2], 0.001f)
    }

    @Test
    fun `phantom speed guard defers calories if distance has not increased`() = runBlocking {
        val distance = MutableStateFlow(0f)
        val speed = MutableStateFlow(20f)
        var time = 1_000L
        val results = mutableListOf<Float>()
        val job = launch(Dispatchers.Unconfined) {
            useCase(distance, speed, MutableStateFlow(defaultUser), clockMs = { time }).toList(results)
        }

        time += 10_000L
        speed.value = 21f // Moving according to GPS speed, but no distance yet
        assertEquals(0f, results.last(), 0.001f)

        time += 10_000L
        distance.value = 0.1f // Distance confirms it: all 20 seconds count
        assertEquals(3.111f, results.last(), 0.001f) // MET 8.0 * 70kg * 20s/3600s
        job.cancel()
    }

    @Test
    fun `points delivered together count by the time they were measured`() {
        val counter = CalorieCounter()
        // 100 seconds at 20 km/h, processed in an instant
        val total = (0..100).sumOf { second ->
            counter.onPoint(second * 0.00556f, 20f, 70f, 1_000L + second * 1_000L).toDouble()
        }
        assertEquals(15.555, total, 0.01) // MET 8.0 * 70kg * 100s/3600s
    }

    @Test
    fun `time before a reset is not counted`() {
        val counter = CalorieCounter()
        counter.onPoint(1f, 20f, 70f, 1_000L)
        counter.reset()
        assertEquals(0f, counter.onPoint(1.1f, 20f, 70f, 21_000L), 0f)
        assertEquals(1.555f, counter.onPoint(1.2f, 20f, 70f, 31_000L), 0.001f)
    }
}
