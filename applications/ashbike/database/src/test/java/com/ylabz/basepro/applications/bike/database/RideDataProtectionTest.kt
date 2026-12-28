package com.ylabz.basepro.applications.bike.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.ashbike.database.BikeRideDatabase
import com.zoewave.probase.ashbike.database.BikeRideEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Saved rides must survive any change to the database. */
@RunWith(AndroidJUnit4::class)
class RideDataProtectionTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `rides are kept when the database version has no migration`() = runTest {
        val name = "protection_test"
        BikeRideDatabase.builder(context, name).build().run {
            bikeRideDao.insertRide(ride)
            close()
        }
        setVersion(name, 99)

        val mismatched = BikeRideDatabase.builder(context, name).build()
        val result = runCatching { mismatched.bikeRideDao.getAllRidesBasicOnce() }
        mismatched.close()
        assertThat(result.isFailure).isTrue() // Refuses to open rather than starting empty

        setVersion(name, 1)
        val reopened = BikeRideDatabase.builder(context, name).build()
        assertThat(reopened.bikeRideDao.getAllRidesBasic().first().map { it.rideId }).containsExactly("ride")
        reopened.close()
    }

    @Test
    fun `every database version has its schema file`() = runTest {
        val name = "version_test"
        BikeRideDatabase.builder(context, name).build().run {
            bikeRideDao.getAllRidesBasicOnce()
            close()
        }
        val current = SQLiteDatabase
            .openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READONLY)
            .use { it.version }

        val exported = SCHEMAS.listFiles().orEmpty().map { it.name }
        assertThat(exported).containsAtLeastElementsIn((1..current).map { "$it.json" })
    }

    private fun setVersion(name: String, version: Int) =
        SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE)
            .use { it.version = version }

    private val ride = BikeRideEntity(
        rideId = "ride", startTime = 500, endTime = 9_000, totalDistance = 10f, averageSpeed = 1f,
        maxSpeed = 2f, elevationGain = 0f, elevationLoss = 0f, caloriesBurned = 0,
        startLat = 0.0, startLng = 0.0, endLat = 0.0, endLng = 0.0
    )

    private companion object {
        val SCHEMAS = File("schemas/com.zoewave.probase.ashbike.database.BikeRideDatabase")
    }
}
