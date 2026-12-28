package com.zoewave.probase.ashbike.wear

import android.content.ComponentName
import android.content.Context
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.wear.complication.AshBikeComplicationService
import com.zoewave.probase.ashbike.wear.tile.AshBikeTileService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Redraws the tile and the watch face complication when a ride or the units change. */
class GlanceUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: BikeRideRepo,
    private val settings: AppSettingsRepository
) {
    fun start(scope: CoroutineScope) {
        val rides = repo.getAllRides().map { list -> list.map { it.rideId to it.totalDistance } }
        combine(rides, settings.unitsFlow) { summary, units -> summary to units }
            .distinctUntilChanged()
            .drop(1) // What they already show
            .onEach { refresh() }
            .launchIn(scope)
    }

    private fun refresh() {
        TileService.getUpdater(context).requestUpdate(AshBikeTileService::class.java)
        ComplicationDataSourceUpdateRequester
            .create(context, ComponentName(context, AshBikeComplicationService::class.java))
            .requestUpdateAll()
    }
}
