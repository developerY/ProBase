package com.zoewave.probase.gotmind.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gotMindDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gotmind_learn_prefs"
)

@Singleton
class LearnPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private object Keys {
        val BOOKMARKED_LESSONS = stringSetPreferencesKey("bookmarked_lessons")
        val COMPLETED_LESSONS = stringSetPreferencesKey("completed_lessons")
        val SAVED_WORDS = stringSetPreferencesKey("saved_words")
        val SELECTED_INTERESTS = stringSetPreferencesKey("selected_interests")
        val OFFLINE_DOWNLOADS = booleanPreferencesKey("offline_downloads")
        val AUDIO_NARRATION = booleanPreferencesKey("audio_narration")
    }

    val userStateFlow: Flow<LearnUserLearningState> = context.gotMindDataStore.data.map { prefs ->
        LearnUserLearningState(
            bookmarkedLessonIds = prefs[Keys.BOOKMARKED_LESSONS]
                ?: setOf("ocean_tides", "japanese_chado"),
            completedLessonIds = prefs[Keys.COMPLETED_LESSONS]
                ?: setOf("solar_system", "stars_born"),
            savedWordIds = prefs[Keys.SAVED_WORDS]
                ?: setOf("petrichor", "komorebi"),
            selectedInterests = prefs[Keys.SELECTED_INTERESTS]
                ?: setOf("Science", "Nature", "History"),
            offlineDownloadsEnabled = prefs[Keys.OFFLINE_DOWNLOADS] ?: true,
            audioNarrationEnabled = prefs[Keys.AUDIO_NARRATION] ?: false
        )
    }

    suspend fun toggleBookmark(lessonId: String) {
        context.gotMindDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKED_LESSONS]
                ?: setOf("ocean_tides", "japanese_chado")
            prefs[Keys.BOOKMARKED_LESSONS] =
                if (current.contains(lessonId)) current - lessonId else current + lessonId
        }
    }

    suspend fun markLessonCompleted(lessonId: String) {
        context.gotMindDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_LESSONS]
                ?: setOf("solar_system", "stars_born")
            prefs[Keys.COMPLETED_LESSONS] = current + lessonId
        }
    }

    suspend fun toggleSavedWord(wordId: String) {
        context.gotMindDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_WORDS]
                ?: setOf("petrichor", "komorebi")
            prefs[Keys.SAVED_WORDS] =
                if (current.contains(wordId)) current - wordId else current + wordId
        }
    }

    suspend fun toggleInterest(interest: String) {
        context.gotMindDataStore.edit { prefs ->
            val current = prefs[Keys.SELECTED_INTERESTS]
                ?: setOf("Science", "Nature", "History")
            prefs[Keys.SELECTED_INTERESTS] =
                if (current.contains(interest)) current - interest else current + interest
        }
    }

    suspend fun setOfflineDownloads(enabled: Boolean) {
        context.gotMindDataStore.edit { prefs ->
            prefs[Keys.OFFLINE_DOWNLOADS] = enabled
        }
    }

    suspend fun setAudioNarration(enabled: Boolean) {
        context.gotMindDataStore.edit { prefs ->
            prefs[Keys.AUDIO_NARRATION] = enabled
        }
    }
}
