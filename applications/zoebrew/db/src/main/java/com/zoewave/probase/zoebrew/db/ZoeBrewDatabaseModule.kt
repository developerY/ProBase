package com.zoewave.probase.zoebrew.db

import android.content.Context
import androidx.room3.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ZoeBrewDatabaseModule {

    @Provides
    @Singleton
    fun provideZoeBrewDatabase(
        @ApplicationContext context: Context,
        @javax.inject.Named("isDebug") isDebug: Boolean
    ): ZoeBrewDatabase {
        return Room.databaseBuilder(
            context,
            ZoeBrewDatabase::class.java,
            "zoebrew_mobile.db"
        ).apply {
            if (isDebug) {
                fallbackToDestructiveMigration()
            }
        }.build()
    }

    @Provides
    @Singleton
    fun provideZoeBrewDao(database: ZoeBrewDatabase): ZoeBrewDao = database.zoeBrewDao()
}
