package com.zoewave.probase.goswift.data

import com.zoewave.probase.goswift.data.sync.WatchLog
import com.zoewave.probase.goswift.data.sync.WatchLogSender
import com.zoewave.probase.goswift.database.ShotDao
import com.zoewave.probase.goswift.database.asEntity
import com.zoewave.probase.goswift.database.asExternalModel
import com.zoewave.probase.goswift.model.CaffeineShot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Optional
import javax.inject.Inject
import kotlin.jvm.optionals.getOrNull

class ShotRepositoryImpl @Inject constructor(
    private val shotDao: ShotDao,
    private val watchLogSender: Optional<WatchLogSender>
) : ShotRepository {
    override fun getAllShots(): Flow<List<CaffeineShot>> {
        return shotDao.getAllShots().map { entities ->
            entities.map { it.asExternalModel() }
        }
    }

    override suspend fun addShot(shot: CaffeineShot) {
        shotDao.insertShot(shot.asEntity())
        if (!shot.isPlanned) {
            watchLogSender.getOrNull()?.send(
                WatchLog.Caffeine(shot.id, shot.timestamp, shot.sourceName, shot.mg)
            )
        }
    }

    override suspend fun deleteShot(id: String) {
        shotDao.deleteShot(id)
    }

    override suspend fun deleteAllShots() {
        shotDao.deleteAllShots()
    }
}
