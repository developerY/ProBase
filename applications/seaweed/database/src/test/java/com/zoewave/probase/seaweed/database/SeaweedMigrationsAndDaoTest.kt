package com.zoewave.probase.seaweed.database

import android.database.sqlite.SQLiteDatabase
import androidx.room3.Room
import com.zoewave.probase.seaweed.model.SeaweedThemeConfig
import com.zoewave.probase.seaweed.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SeaweedMigrationsAndDaoTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var inMemoryDb: SeaweedDatabase

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        inMemoryDb = Room.inMemoryDatabaseBuilder(context, SeaweedDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        inMemoryDb.close()
    }

    @Test
    fun `envelopeDao supports CRUD incrementSpent moveFunds and deleteAllEnvelopes`() = runTest {
        val dao = inMemoryDb.envelopeDao

        dao.insertOrUpdate(
            EnvelopeEntity(
                envelopeId = "env_dining",
                name = "Dining",
                limitMinor = 30000L,
                spentMinor = 5000L,
                categoryIdsJson = "[\"dining\"]",
                priority = "FLEXIBLE",
                createdAtEpochMs = 1000L
            )
        )
        dao.insertOrUpdate(
            EnvelopeEntity(
                envelopeId = "env_groceries",
                name = "Groceries",
                limitMinor = 50000L,
                spentMinor = 10000L,
                categoryIdsJson = "[\"groceries\"]",
                priority = "CRITICAL",
                createdAtEpochMs = 1000L
            )
        )

        dao.incrementSpent("env_dining", 2500L)
        assertEquals(7500L, dao.getEnvelopeById("env_dining")?.spentMinor)

        dao.moveFunds(fromId = "env_groceries", toId = "env_dining", amountMinor = 10000L)
        assertEquals(40000L, dao.getEnvelopeById("env_groceries")?.limitMinor)
        assertEquals(40000L, dao.getEnvelopeById("env_dining")?.limitMinor)

        dao.deleteById("env_dining")
        assertNull(dao.getEnvelopeById("env_dining"))

        dao.deleteAllEnvelopes()
        assertEquals(0, dao.observeAllEnvelopes().first().size)
    }

    @Test
    fun `migration 1 to 3 preserves v1 transactions and legacy user_settings without destructive drop`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val dbFile = tempFolder.newFile("seaweed_v1_upgrade.db")

        // Create a v1 SQLite database containing legacy `currency` column in user_settings
        // and no `envelopes` table, populated with real user ledger rows.
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { rawDb ->
            rawDb.execSQL(
                "CREATE TABLE `transactions` (" +
                    "`id` TEXT NOT NULL, `amountCents` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, " +
                    "`description` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `receiptUri` TEXT, " +
                    "`defaultType` TEXT NOT NULL, `userOverrideType` TEXT, `recurringId` TEXT, " +
                    "`latitude` REAL, `longitude` REAL, `cardId` TEXT, PRIMARY KEY(`id`))"
            )
            rawDb.execSQL(
                "INSERT INTO `transactions` (`id`, `amountCents`, `categoryId`, `description`, `timestamp`, `defaultType`) " +
                    "VALUES ('tx_legacy_1', -4250, 'dining', 'Legacy Bistro', 1715000000000, 'WANT')"
            )
            rawDb.execSQL(
                "CREATE TABLE `user_settings` (" +
                    "`id` INTEGER NOT NULL, `monthlyIncome` REAL NOT NULL, `currency` TEXT NOT NULL, " +
                    "`themeConfig` TEXT NOT NULL, `themeMode` TEXT NOT NULL, PRIMARY KEY(`id`))"
            )
            rawDb.execSQL(
                "INSERT INTO `user_settings` (`id`, `monthlyIncome`, `currency`, `themeConfig`, `themeMode`) " +
                    "VALUES (0, 6200.0, 'USD', 'CORAL', 'DARK')"
            )
            rawDb.version = 1
        }

        val migratedDb = Room.databaseBuilder(context, SeaweedDatabase::class.java, dbFile.absolutePath)
            .addMigrations(SeaweedMigrations.MIGRATION_1_2, SeaweedMigrations.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val txs = migratedDb.transactionDao.getAllTransactions().first()
            assertEquals(1, txs.size)
            assertEquals("tx_legacy_1", txs.first().id)
            assertEquals(-4250L, txs.first().amountCents)

            val settings = migratedDb.userSettingsDao.getUserSettings().first()
            assertNotNull(settings)
            assertEquals(6200.0, settings!!.monthlyIncome, 0.001)
            assertEquals(SeaweedThemeConfig.CORAL, settings.themeConfig)
            assertEquals(ThemeMode.DARK, settings.themeMode)

            // Confirm v3 envelopes table exists and accepts writes post-migration
            migratedDb.envelopeDao.insertOrUpdate(
                EnvelopeEntity(
                    envelopeId = "env_post_mig",
                    name = "Post Migration Envelope",
                    limitMinor = 20000L,
                    spentMinor = 0L,
                    categoryIdsJson = "[\"dining\"]",
                    priority = "NORMAL",
                    createdAtEpochMs = 1715000000000L
                )
            )
            assertEquals(1, migratedDb.envelopeDao.observeAllEnvelopes().first().size)
        } finally {
            migratedDb.close()
        }
    }
}
