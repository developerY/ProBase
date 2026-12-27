package com.zoewave.probase.gotmind.features.calm.data

import com.zoewave.probase.gotmind.data.repository.AppSettingsRepository
import com.zoewave.probase.gotmind.database.FavoriteExerciseEntity
import com.zoewave.probase.gotmind.database.SavedSoundMixEntity
import com.zoewave.probase.gotmind.database.SessionRecordEntity
import com.zoewave.probase.gotmind.database.dao.CalmDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CalmRepository @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository,
    private val calmDao: CalmDao
) {
    val quietStartingBell = appSettingsRepository.quietStartingBellFlow
    val quietEndingBell = appSettingsRepository.quietEndingBellFlow
    val quietBackgroundSound = appSettingsRepository.quietBackgroundSoundFlow
    val quietSilentMode = appSettingsRepository.quietSilentModeFlow
    val quietScreenDimming = appSettingsRepository.quietScreenDimmingFlow
    val weeklyGoalTarget = appSettingsRepository.weeklyGoalTargetFlow
    val breathingAudioEnabled = appSettingsRepository.breathingAudioEnabledFlow

    suspend fun setQuietStartingBell(enabled: Boolean) = appSettingsRepository.setQuietStartingBell(enabled)
    suspend fun setQuietEndingBell(enabled: Boolean) = appSettingsRepository.setQuietEndingBell(enabled)
    suspend fun setQuietBackgroundSound(sound: String) = appSettingsRepository.setQuietBackgroundSound(sound)
    suspend fun setQuietSilentMode(enabled: Boolean) = appSettingsRepository.setQuietSilentMode(enabled)
    suspend fun setQuietScreenDimming(enabled: Boolean) = appSettingsRepository.setQuietScreenDimming(enabled)
    suspend fun setWeeklyGoalTarget(target: Int) = appSettingsRepository.setWeeklyGoalTarget(target)
    suspend fun setBreathingAudioEnabled(enabled: Boolean) = appSettingsRepository.setBreathingAudioEnabled(enabled)

    val savedSoundMixes: Flow<List<SavedSoundMixEntity>> = calmDao.getAllSavedMixes()
    val favoriteExercises: Flow<List<FavoriteExerciseEntity>> = calmDao.getAllFavorites()
    val recentSessions: Flow<List<SessionRecordEntity>> = calmDao.getAllSessions()

    val totalMinutes: Flow<Int> = appSettingsRepository.zenStatsFlow.map { it.totalMindfulMinutes }

    // We can count sessions manually or just use totalMinutes for now
    val totalSessionsCount: Flow<Int> = recentSessions.map { it.size }

    val thisWeekCount: Flow<Int> = recentSessions.map { sessions ->
        val oneWeekAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L)
        sessions.count { it.timestamp >= oneWeekAgo }
    }

    suspend fun saveOrRemoveMix(sounds: Set<com.zoewave.probase.gotmind.model.calm.SoundscapeId>, alreadySaved: Boolean) {
        val key = sounds.sortedBy { it.ordinal }.joinToString("|") { it.name }
        if (alreadySaved) {
            calmDao.deleteMix(key)
        } else {
            calmDao.insertMix(SavedSoundMixEntity(
                mixKey = key,
                soundIdsCsv = sounds.joinToString(",") { it.name },
                displayTitle = "Custom Mix (${sounds.size} sounds)"
            ))
        }
    }

    suspend fun toggleFavoriteExercise(id: String, title: String, iconType: String, isFav: Boolean) {
        if (isFav) {
            calmDao.deleteFavorite(id)
        } else {
            calmDao.insertFavorite(FavoriteExerciseEntity(id, title, iconType))
        }
    }

    suspend fun logCompletedSession(title: String, categoryLabel: String, durationMinutes: Int) {
        if (durationMinutes > 0) {
            appSettingsRepository.addMindfulMinutes(durationMinutes)
            calmDao.insertSession(SessionRecordEntity(
                title = title,
                subtitle = categoryLabel,
                durationMinutes = durationMinutes
            ))
        }
    }
}
