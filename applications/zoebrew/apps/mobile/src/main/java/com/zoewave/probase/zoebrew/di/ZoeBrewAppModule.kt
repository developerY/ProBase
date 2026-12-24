package com.zoewave.probase.zoebrew.di

import com.zoewave.probase.zoebrew.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named

@Module
@InstallIn(SingletonComponent::class)
object ZoeBrewAppModule {
    @Provides
    @Named("demoFixturesEnabled")
    fun provideDemoFixturesEnabled(): Boolean = BuildConfig.DEMO_FIXTURES

    @Provides
    @Named("isDebug")
    fun provideIsDebug(): Boolean = BuildConfig.DEBUG
}
