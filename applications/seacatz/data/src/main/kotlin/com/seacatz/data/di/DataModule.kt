package com.seacatz.data.di

import android.content.Context
import androidx.room3.Room
import com.seacatz.core.database.SeaCatzDatabase
import com.seacatz.core.database.dao.LocationDao
import com.seacatz.core.database.dao.PreferencesDao
import com.seacatz.core.database.dao.SafetyDao
import com.seacatz.core.database.dao.SnapshotCacheDao
import com.seacatz.core.domain.repository.LocationRepository
import com.seacatz.core.domain.repository.OceanRepository
import com.seacatz.core.domain.repository.PreferencesRepository
import com.seacatz.core.domain.repository.SafetyRepository
import com.seacatz.core.network.adapter.OpenMeteoProviderAdapter
import com.seacatz.data.repository.LocationRepositoryImpl
import com.seacatz.data.repository.OceanRepositoryImpl
import com.seacatz.data.repository.PreferencesRepositoryImpl
import com.seacatz.data.repository.SafetyRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataProvidesModule {

    @Provides
    @Singleton
    fun provideSeaCatzDatabase(@ApplicationContext context: Context): SeaCatzDatabase {
        return Room.databaseBuilder(
            context,
            SeaCatzDatabase::class.java,
            "seacatz_coastal.db",
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideLocationDao(db: SeaCatzDatabase): LocationDao = db.locationDao()

    @Provides
    fun provideSnapshotCacheDao(db: SeaCatzDatabase): SnapshotCacheDao = db.snapshotCacheDao()

    @Provides
    fun provideSafetyDao(db: SeaCatzDatabase): SafetyDao = db.safetyDao()

    @Provides
    fun providePreferencesDao(db: SeaCatzDatabase): PreferencesDao = db.preferencesDao()

    @Provides
    @Singleton
    fun provideOpenMeteoAdapter(): OpenMeteoProviderAdapter = OpenMeteoProviderAdapter()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindsModule {

    @Binds
    @Singleton
    abstract fun bindOceanRepository(impl: OceanRepositoryImpl): OceanRepository

    @Binds
    @Singleton
    abstract fun bindLocationRepository(impl: LocationRepositoryImpl): LocationRepository

    @Binds
    @Singleton
    abstract fun bindSafetyRepository(impl: SafetyRepositoryImpl): SafetyRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository
}
