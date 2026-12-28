package com.zoewave.probase.ashbike.database

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.ColumnTypeConverters
import com.zoewave.probase.ashbike.database.converter.Converters

/**
 * To change the schema: raise `version`, add a migration in [builder], and commit the new file in
 * `schemas/`. `RideDataProtectionTest` fails if the file is missing.
 */
@Database(
    entities = [BikeRideEntity::class, RideLocationEntity::class],
    version = 1,
    exportSchema = true
)
@ColumnTypeConverters(Converters::class)
@Suppress("ROOM_MISSING_CONSTRUCTED_BY")
abstract class BikeRideDatabase : RoomDatabase() {
    abstract val bikeRideDao: BikeRideDao

    companion object {
        const val DATABASE_NAME = "ashbike_db"

        /**
         * Never add a destructive fallback here. Without a migration the app then fails to open,
         * which testing catches; with a fallback it silently erases every saved ride.
         */
        fun builder(context: Context, name: String = DATABASE_NAME): RoomDatabase.Builder<BikeRideDatabase> =
            Room.databaseBuilder(context, BikeRideDatabase::class.java, name)
    }
}
