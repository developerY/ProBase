package com.zoewave.probase.ashbike.mobile.di

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import com.zoewave.probase.features.health.core.di.AppHealthPermissionPolicy
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AshBike's Health Connect permission set.
 *
 * Each app binds its own [AppHealthPermissionPolicy] so Play-policy scoping in one app can never
 * silently break another app's sync again. This set 1:1 covers every record type AshBike writes:
 * - Ride sync (`SyncRideUseCase`): ExerciseSession, Distance, TotalCaloriesBurned.
 * Guarded by [AshBikeHealthPermissionPolicyTest].
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class AshBikeHealthPermissionModule {

    @Binds
    @Singleton
    abstract fun bindHealthPermissionPolicy(
        impl: AshBikeHealthPermissionPolicy
    ): AppHealthPermissionPolicy
}

@Singleton
class AshBikeHealthPermissionPolicy @Inject constructor() : AppHealthPermissionPolicy {
    override val permissions: Set<String> = setOf(
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(DistanceRecord::class),
        HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class)
    )
}
