package com.zoewave.probase.seaweed.database.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.zoewave.probase.seaweed.database.SeaweedDatabase
import com.zoewave.probase.seaweed.database.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSeaweedDatabase(@ApplicationContext ctx: Context): SeaweedDatabase =
        Room.databaseBuilder(ctx, SeaweedDatabase::class.java, SeaweedDatabase.DATABASE_NAME)
            .setDriver(BundledSQLiteDriver())
            .addMigrations(
                com.zoewave.probase.seaweed.database.SeaweedMigrations.MIGRATION_1_2,
                com.zoewave.probase.seaweed.database.SeaweedMigrations.MIGRATION_2_3
            )
            .build()

    @Provides
    @Singleton
    fun provideTransactionDao(db: SeaweedDatabase): TransactionDao =
        db.transactionDao

    @Provides
    @Singleton
    fun provideRecurringExpenseDao(db: SeaweedDatabase) = db.recurringExpenseDao

    @Provides
    @Singleton
    fun provideUserSettingsDao(db: SeaweedDatabase) = db.userSettingsDao

    @Provides
    @Singleton
    fun provideBudgetTargetDao(db: SeaweedDatabase) = db.budgetTargetDao

    @Provides
    @Singleton
    fun provideCategoryDao(db: SeaweedDatabase) = db.categoryDao

    @Provides
    @Singleton
    fun provideCreditCardDao(db: SeaweedDatabase) = db.creditCardDao

    @Provides
    @Singleton
    fun provideEnvelopeDao(db: SeaweedDatabase): com.zoewave.probase.seaweed.database.EnvelopeDao = db.envelopeDao
}
