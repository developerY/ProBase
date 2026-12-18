package com.zoewave.probase.seacatz.mobile.di

import com.seacatz.brain.ActivityRuleBook
import com.seacatz.brain.SeaCatzBrain
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BrainModule {

    @Provides
    @Singleton
    fun provideActivityRuleBook(): ActivityRuleBook = ActivityRuleBook.tarifaPilot()

    @Provides
    @Singleton
    fun provideSeaCatzBrain(ruleBook: ActivityRuleBook): SeaCatzBrain = SeaCatzBrain(ruleBook = ruleBook)
}
