package com.zoewave.probase.gotmind.features.calm.di

import com.zoewave.probase.gotmind.features.calm.audio.ZenAudioEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CalmModule {

    @Provides
    @Singleton
    fun provideZenAudioEngine(coordinator: com.zoewave.probase.gotmind.data.audio.GotMindAudioCoordinator): ZenAudioEngine {
        return ZenAudioEngine(coordinator)
    }
}