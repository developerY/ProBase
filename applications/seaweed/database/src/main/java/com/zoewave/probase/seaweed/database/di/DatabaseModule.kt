package com.zoewave.probase.seaweed.database.di

import androidx.sqlite.execSQL

import android.content.Context
import androidx.room3.Room
import com.zoewave.probase.seaweed.database.SeaweedDatabase
import com.zoewave.probase.seaweed.database.TransactionDao
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    val MIGRATION_1_2 = object : androidx.room3.migration.Migration(1, 2) {
        override suspend fun migrate(connection: androidx.sqlite.SQLiteConnection) {
            connection.execSQL("""
                CREATE TABLE IF NOT EXISTS `envelopes` (
                    `envelopeId` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `limitMinor` INTEGER NOT NULL,
                    `spentMinor` INTEGER NOT NULL DEFAULT 0,
                    `categoryIdsJson` TEXT NOT NULL DEFAULT '[]',
                    `priority` TEXT NOT NULL DEFAULT 'NORMAL',
                    `createdAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`envelopeId`)
                )
            """.trimIndent())
        }
    }


    @Provides
    @Singleton
    fun provideSeaweedDatabase(@ApplicationContext ctx: Context): SeaweedDatabase =
        Room.databaseBuilder(ctx, SeaweedDatabase::class.java, SeaweedDatabase.DATABASE_NAME)
            .setDriver(BundledSQLiteDriver())
            .addMigrations(MIGRATION_1_2)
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
