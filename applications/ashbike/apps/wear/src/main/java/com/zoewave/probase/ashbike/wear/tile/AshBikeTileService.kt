@file:OptIn(ExperimentalHorologistApi::class)

package com.zoewave.probase.ashbike.wear.tile

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import com.google.android.horologist.annotations.ExperimentalHorologistApi
import com.google.android.horologist.tiles.SuspendingTileService
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.wear.MainActivity
import com.zoewave.probase.ashbike.wear.R
import com.zoewave.probase.ashbike.wear.features.rides.weeklyDistance
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Distance over the last seven days, and a button that starts a ride. */
@AndroidEntryPoint
class AshBikeTileService : SuspendingTileService() {

    @Inject lateinit var repo: BikeRideRepo
    @Inject lateinit var settings: AppSettingsRepository

    override suspend fun tileRequest(requestParams: RequestBuilders.TileRequest): TileBuilders.Tile {
        val units = UnitSystem.fromSetting(settings.unitsFlow.first())
        val meters = weeklyDistance(repo.getAllRides().first(), LocalDate.now(), ZoneId.systemDefault())
            .sumOf { it.meters.toDouble() }.toFloat()

        val layout = materialScope(this, requestParams.deviceConfiguration) {
            primaryLayout(
                titleSlot = { text(getString(R.string.applications_ashbike_apps_wear_tile_period).layoutString) },
                mainSlot = {
                    text(
                        getString(
                            R.string.applications_ashbike_apps_wear_tile_distance,
                            units.distance(meters),
                            units.distanceLabel
                        ).layoutString,
                        typography = Typography.DISPLAY_SMALL
                    )
                },
                bottomSlot = {
                    textEdgeButton(onClick = startRide()) {
                        text(getString(R.string.applications_ashbike_apps_wear_tile_start).layoutString)
                    }
                },
                onClick = open("open", ActionBuilders.AndroidActivity.Builder())
            )
        }
        return TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            // The seven days move on at midnight even without a new ride.
            .setFreshnessIntervalMillis(60 * 60_000L)
            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout))
            .build()
    }

    override suspend fun resourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ResourceBuilders.Resources =
        ResourceBuilders.Resources.Builder().setVersion(RESOURCES_VERSION).build()

    private fun startRide() = open(
        "start",
        ActionBuilders.AndroidActivity.Builder()
            .addKeyToExtraMapping(MainActivity.EXTRA_START_RIDE, ActionBuilders.booleanExtra(true))
    )

    private fun open(id: String, activity: ActionBuilders.AndroidActivity.Builder): Clickable =
        Clickable.Builder()
            .setId(id)
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        activity.setPackageName(packageName).setClassName(MainActivity::class.java.name).build()
                    )
                    .build()
            )
            .build()

    private companion object {
        const val RESOURCES_VERSION = "1"
    }
}
