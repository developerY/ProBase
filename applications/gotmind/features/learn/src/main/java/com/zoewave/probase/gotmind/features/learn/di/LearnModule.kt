package com.zoewave.probase.gotmind.features.learn.di

import com.zoewave.probase.gotmind.data.audio.GotMindAudioCoordinator
import com.zoewave.probase.gotmind.features.learn.audio.LearnAmbientAudioController
import com.zoewave.probase.gotmind.features.learn.audio.LearnAmbientAudioPlayer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LearnModule {

    @Provides
    @Singleton
    fun provideLearnAmbientAudioController(coordinator: GotMindAudioCoordinator): LearnAmbientAudioController {
        return LearnAmbientAudioPlayer(coordinator)
    }
}
