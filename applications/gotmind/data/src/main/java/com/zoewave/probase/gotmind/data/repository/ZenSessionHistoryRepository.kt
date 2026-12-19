package com.zoewave.probase.gotmind.data.repository

import com.zoewave.probase.gotmind.database.SessionRecordEntity
import com.zoewave.probase.gotmind.database.dao.CalmDao
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class ZenSessionHistoryRepository @Inject constructor(
    private val calmDao: CalmDao,
    private val appSettingsRepository: AppSettingsRepository
) {
    suspend fun recordSession(title: String, categoryLabel: String, durationMinutes: Int) {
        if (durationMinutes > 0) {
            appSettingsRepository.addMindfulMinutes(durationMinutes)
            calmDao.insertSession(
                SessionRecordEntity(
                    title = title,
                    subtitle = categoryLabel,
                    durationMinutes = durationMinutes
                )
            )
        }
    }

    val allSessions: Flow<List<SessionRecordEntity>> = calmDao.getAllSessions()
}