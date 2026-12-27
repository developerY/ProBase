package com.zoewave.probase.gotmind.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GotMindMigrationTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @After
    fun tearDown() {
        context.deleteDatabase(DB_NAME)
    }

    @Test
    fun version5UpgradeKeepsScores() = assertUpgradeKeepsScores(oldVersion = 5)

    @Test
    fun resetVersion1UpgradeKeepsScores() = assertUpgradeKeepsScores(oldVersion = 1)

    private fun assertUpgradeKeepsScores(oldVersion: Int) = runTest {
        createShippedDatabase(oldVersion)
        val database = Room.databaseBuilder(context, GotMindDatabase::class.java, DB_NAME)
            .addMigrations(*GOTMIND_MIGRATIONS)
            .build()
        try {
            assertEquals(9500, database.scoreDao().getTopScores().first().single().value)
            assertEquals(1200, database.membloxScoreDao().getAllTopScores().first().single().score)
            assertEquals(0, database.learnCatalogDao().countLessons())
            assertEquals(0, database.calmDao().getAllSessions().first().size)
        } finally {
            database.close()
        }
    }

    /** The three score tables as they were in the version 5 and post-reset version 1 schemas. */
    private fun createShippedDatabase(version: Int) {
        val file = context.getDatabasePath(DB_NAME).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE scores (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, value INTEGER NOT NULL, timestamp INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE memblox_scores (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, score INTEGER NOT NULL, difficulty TEXT NOT NULL, bestStreak INTEGER NOT NULL, accuracy REAL NOT NULL, powerUpsUsed INTEGER NOT NULL, timestamp INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE mindwave_scores (id TEXT NOT NULL, score INTEGER NOT NULL, level INTEGER NOT NULL, timestamp INTEGER NOT NULL, PRIMARY KEY(id))")
            db.execSQL("INSERT INTO scores (value, timestamp) VALUES (9500, 1)")
            db.execSQL("INSERT INTO memblox_scores (score, difficulty, bestStreak, accuracy, powerUpsUsed, timestamp) VALUES (1200, 'EASY', 3, 0.9, 0, 1)")
            db.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
            db.execSQL("INSERT INTO room_master_table (id, identity_hash) VALUES (42, 'old-schema-hash')")
            db.version = version
        }
    }

    private companion object {
        const val DB_NAME = "migration-test.db"
    }
}
