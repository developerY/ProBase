package com.zoewave.probase.goswift.data.di

import com.zoewave.probase.goswift.data.health.HealthConnectRepositoryImpl
import com.zoewave.probase.goswift.data.health.HealthRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class HealthModule {
    @Binds
    @Singleton
    abstract fun bindHealthRepository(
        impl: HealthConnectRepositoryImpl
    ): HealthRepository
}
