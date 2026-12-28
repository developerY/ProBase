package com.zoewave.probase.ashbike.mobile.di

import androidx.health.connect.client.permission.HealthPermission
import com.zoewave.ashbike.mobile.rides.domain.SyncRideUseCase
import com.zoewave.ashbike.model.bike.BikeRide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards AshBike's Health Connect permission set against the record types the app actually
 * reads and writes. A type that is requested nowhere can be granted nowhere, so any gap here
 * silently breaks ride sync (Nov 2026 outage).
 */
class AshBikeHealthPermissionPolicyTest {

    private val policy = AshBikeHealthPermissionPolicy()

    @Test
    fun policy_coversEveryRecordSyncWrites() {
        // A ride may carry heart rate, for example from the watch. It must not be exported.
        listOf(fakeRide(withHeartRate = false), fakeRide(withHeartRate = true)).forEach { ride ->
            SyncRideUseCase()(ride).forEach { record ->
                assertTrue(
                    "AshBike policy is missing the write permission for ${record::class.simpleName}",
                    policy.permissions.contains(HealthPermission.getWritePermission(record::class))
                )
            }
        }
    }

    @Test
    fun policy_requestsNothingBeyondWhatSyncWrites() {
        val written = SyncRideUseCase()(fakeRide(withHeartRate = true))
            .map { HealthPermission.getWritePermission(it::class) }
            .toSet()
        assertEquals(written, policy.permissions)
    }

    @Test
    fun policy_isWriteOnlyExportSet() {
        // AshBike exports rides to Health Connect (WRITE ONLY) and does not read records back.
        // Google Play rejects READ permissions if data read from Health Connect is not rendered in-app.
        assertTrue(policy.permissions.all { it.startsWith("android.permission.health.WRITE_") })
    }

    private fun fakeRide(withHeartRate: Boolean) = BikeRide(
        rideId = "test-ride",
        startTime = 1_700_000_000_000L,
        endTime = 1_700_000_000_000L + 3_600_000L,
        totalDistance = 12_500f,
        averageSpeed = 3.5f,
        maxSpeed = 9.0f,
        elevationGain = 120f,
        elevationLoss = 115f,
        caloriesBurned = 320,
        avgHeartRate = if (withHeartRate) 128 else null,
        maxHeartRate = if (withHeartRate) 151 else null,
        isHealthDataSynced = false,
        isAcknowledged = false,
        healthConnectRecordId = null,
        weatherCondition = null,
        rideType = "Road",
        notes = null,
        rating = null,
        bikeId = null,
        batteryStart = null,
        batteryEnd = null,
        startLat = 40.0,
        startLng = -74.0,
        endLat = 40.1,
        endLng = -74.1,
        locations = emptyList()
    )
}
