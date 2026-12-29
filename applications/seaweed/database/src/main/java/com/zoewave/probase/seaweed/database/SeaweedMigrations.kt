package com.zoewave.probase.seaweed.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Explicit non-destructive Room 3 migrations for [SeaweedDatabase].
 *
 * Safely upgrades v1 and v2 installations (including v1 `user_settings` schemas containing a
 * deprecated `currency` column or missing newer AI configuration flags) to v3 without dropping
 * user transactions, budgets, recurring bills, categories, credit cards, or envelopes.
 */
object SeaweedMigrations {

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override suspend fun migrate(connection: SQLiteConnection) {
            ensureBaseV2Tables(connection)
            rebuildUserSettingsToV3Shape(connection)
        }
    }

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override suspend fun migrate(connection: SQLiteConnection) {
            ensureBaseV2Tables(connection)
            rebuildUserSettingsToV3Shape(connection)
            connection.execSQL(
                "CREATE TABLE IF NOT EXISTS `envelopes` (" +
                    "`envelopeId` TEXT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`limitMinor` INTEGER NOT NULL, " +
                    "`spentMinor` INTEGER NOT NULL, " +
                    "`categoryIdsJson` TEXT NOT NULL, " +
                    "`priority` TEXT NOT NULL, " +
                    "`createdAtEpochMs` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`envelopeId`))"
            )
        }
    }

    private fun ensureBaseV2Tables(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `transactions` (" +
                "`id` TEXT NOT NULL, `amountCents` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, " +
                "`description` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `receiptUri` TEXT, " +
                "`defaultType` TEXT NOT NULL, `userOverrideType` TEXT, `recurringId` TEXT, " +
                "`latitude` REAL, `longitude` REAL, `cardId` TEXT, PRIMARY KEY(`id`))"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `recurring_expenses` (" +
                "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `averageAmountCents` INTEGER NOT NULL, " +
                "`frequency` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, " +
                "`nextBillingDate` INTEGER, `defaultType` TEXT NOT NULL, `cardId` TEXT, PRIMARY KEY(`id`))"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `budget_targets` (" +
                "`categoryId` TEXT NOT NULL, `limitAmountCents` INTEGER NOT NULL, PRIMARY KEY(`categoryId`))"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `categories` (" +
                "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `defaultType` TEXT NOT NULL, `icon` TEXT, PRIMARY KEY(`id`))"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `credit_cards` (" +
                "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `bankName` TEXT NOT NULL, " +
                "`lastFourDigits` TEXT NOT NULL, `creditLimitCents` INTEGER NOT NULL, " +
                "`interestRateApr` REAL NOT NULL, `statementDay` INTEGER NOT NULL, `dueDay` INTEGER NOT NULL, " +
                "`isFrozen` INTEGER NOT NULL, `colorHex` TEXT, `cardPurposeContext` TEXT, " +
                "`dailyTransactionLimitCents` INTEGER, `maxSingleTransactionCents` INTEGER, PRIMARY KEY(`id`))"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `card_rewards` (" +
                "`cardId` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `multiplier` REAL NOT NULL, " +
                "`rewardType` TEXT, PRIMARY KEY(`cardId`, `categoryId`))"
        )
    }

    private fun rebuildUserSettingsToV3Shape(connection: SQLiteConnection) {
        val existingColumns = mutableSetOf<String>()
        connection.prepare("PRAGMA table_info(`user_settings`)").use { stmt ->
            while (stmt.step()) {
                existingColumns.add(stmt.getText(1))
            }
        }

        connection.execSQL("DROP TABLE IF EXISTS `user_settings_new`")
        connection.execSQL(
            "CREATE TABLE `user_settings_new` (" +
                "`id` INTEGER NOT NULL, " +
                "`monthlyIncome` REAL NOT NULL, " +
                "`themeConfig` TEXT NOT NULL, " +
                "`themeMode` TEXT NOT NULL, " +
                "`isAiEnabled` INTEGER NOT NULL, " +
                "`aiModel` TEXT NOT NULL, " +
                "`useFirebaseVertexAi` INTEGER NOT NULL, " +
                "`useByokKey` INTEGER NOT NULL, " +
                "`useLocalAi` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )

        if (existingColumns.isNotEmpty()) {
            fun colOrDefault(name: String, defaultSql: String): String =
                if (name in existingColumns) "COALESCE(`$name`, $defaultSql)" else defaultSql

            val selectSql = listOf(
                colOrDefault("id", "0"),
                colOrDefault("monthlyIncome", "0.0"),
                colOrDefault("themeConfig", "'DEFAULT'"),
                colOrDefault("themeMode", "'SYSTEM'"),
                colOrDefault("isAiEnabled", "0"),
                colOrDefault("aiModel", "'gemini-3.8-flash'"),
                colOrDefault("useFirebaseVertexAi", "1"),
                colOrDefault("useByokKey", "0"),
                colOrDefault("useLocalAi", "0")
            ).joinToString(", ")

            connection.execSQL(
                "INSERT OR REPLACE INTO `user_settings_new` (" +
                    "`id`, `monthlyIncome`, `themeConfig`, `themeMode`, `isAiEnabled`, " +
                    "`aiModel`, `useFirebaseVertexAi`, `useByokKey`, `useLocalAi`" +
                    ") SELECT $selectSql FROM `user_settings`"
            )
            connection.execSQL("DROP TABLE `user_settings`")
        }

        connection.execSQL("ALTER TABLE `user_settings_new` RENAME TO `user_settings`")
    }
}
