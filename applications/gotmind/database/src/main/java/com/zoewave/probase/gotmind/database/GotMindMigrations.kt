package com.zoewave.probase.gotmind.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Early builds reached schema version 5, then the version was reset to 1 while tables were still
 * being added, so "version 1" exists on devices with several different table sets. Version 6 is
 * above every number ever used, and each older version upgrades straight to it by creating
 * whatever is missing. The score tables are identical in versions 1, 4 and 5, so scores are kept.
 *
 * This SQL is frozen at version 6: later schema changes need their own migration.
 */
private val VERSION_6_TABLES = listOf(
    "CREATE TABLE IF NOT EXISTS `scores` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `value` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `memblox_scores` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `score` INTEGER NOT NULL, `difficulty` TEXT NOT NULL, `bestStreak` INTEGER NOT NULL, `accuracy` REAL NOT NULL, `powerUpsUsed` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `mindwave_scores` (`id` TEXT NOT NULL, `score` INTEGER NOT NULL, `level` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `saved_sound_mixes` (`mixKey` TEXT NOT NULL, `soundIdsCsv` TEXT NOT NULL, `displayTitle` TEXT NOT NULL, PRIMARY KEY(`mixKey`))",
    "CREATE TABLE IF NOT EXISTS `favorite_exercises` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `iconType` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `session_records` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `learn_subjects` (`id` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `iconType` TEXT NOT NULL, `containerTone` TEXT NOT NULL, `defaultLessonId` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `learn_paths` (`id` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `totalLessons` INTEGER NOT NULL, `lessonTitlesJson` TEXT NOT NULL, `lessonIdsJson` TEXT NOT NULL, `remoteImageUrl` TEXT NOT NULL, `isFeatured` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `learn_lessons` (`id` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `subjectId` TEXT NOT NULL, `categoryLabel` TEXT NOT NULL, `title` TEXT NOT NULL, `hook` TEXT NOT NULL, `readMinutes` INTEGER NOT NULL, `remoteImageUrl` TEXT NOT NULL, `imageContentDescription` TEXT NOT NULL, `pointsJson` TEXT NOT NULL, `knowledgeCheckJson` TEXT NOT NULL, `zenConnectionTitle` TEXT NOT NULL, `zenSoundscapeId` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `learn_daily_words` (`id` TEXT NOT NULL, `publishDate` TEXT NOT NULL, `word` TEXT NOT NULL, `pronunciation` TEXT NOT NULL, `partOfSpeech` TEXT NOT NULL, `definition` TEXT NOT NULL, `exampleSentence` TEXT NOT NULL, `origin` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `learn_crosswords` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `publishDate` TEXT NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `solutionGridJson` TEXT NOT NULL, `cluesJson` TEXT NOT NULL, PRIMARY KEY(`id`))"
)

private class ToVersion6(startVersion: Int) : Migration(startVersion, 6) {
    override suspend fun migrate(connection: SQLiteConnection) {
        // Versions 2 and 3 (development builds, spring 2026) had an incompatible MemBlox table.
        if (startVersion == 2 || startVersion == 3) {
            connection.execSQL("DROP TABLE IF EXISTS `memblox_scores`")
        }
        VERSION_6_TABLES.forEach { connection.execSQL(it) }
    }
}

internal val GOTMIND_MIGRATIONS: Array<Migration> = Array(5) { ToVersion6(startVersion = it + 1) }
