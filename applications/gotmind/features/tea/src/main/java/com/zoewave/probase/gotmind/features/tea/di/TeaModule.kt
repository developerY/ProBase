package com.zoewave.probase.gotmind.features.tea.di

import com.zoewave.probase.gotmind.data.audio.GotMindAudioCoordinator
import com.zoewave.probase.gotmind.features.tea.audio.TeaAudioController
import com.zoewave.probase.gotmind.features.tea.audio.TeaAudioEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TeaModule {

    @Provides
    @Singleton
    fun provideTeaAudioController(coordinator: GotMindAudioCoordinator): TeaAudioController {
        return TeaAudioEngine(coordinator)
    }
}