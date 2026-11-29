package com.zoewave.probase.goswift.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE shots ADD COLUMN sourceName TEXT NOT NULL DEFAULT 'Quick Log'")
        db.execSQL("ALTER TABLE shots ADD COLUMN isPlanned INTEGER NOT NULL DEFAULT 0")
    }
}

@Database(entities = [ShotEntity::class], version = 2)
@Suppress("ROOM_MISSING_CONSTRUCTED_BY")
abstract class GoSwiftDatabase : RoomDatabase() {
    abstract fun shotDao(): ShotDao
}
