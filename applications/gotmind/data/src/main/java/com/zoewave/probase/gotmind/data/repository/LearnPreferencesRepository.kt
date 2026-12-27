package com.zoewave.probase.gotmind.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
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
        val SYNCED_BUNDLE_VERSION = intPreferencesKey("synced_bundle_version")
        val DAILY_DISCOVERY_LESSON_ID = stringPreferencesKey("daily_discovery_lesson_id")
        val DAILY_DISCOVERY_SET_ON = longPreferencesKey("daily_discovery_set_on_epoch_day")
        val ALL_INTERESTS_ORDERED = stringPreferencesKey("all_interests_ordered")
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

    val syncedBundleVersionFlow: Flow<Int> = context.gotMindDataStore.data.map { prefs ->
        prefs[Keys.SYNCED_BUNDLE_VERSION] ?: 0
    }

    val dailyDiscoveryLessonIdFlow: Flow<String> = context.gotMindDataStore.data.map { prefs ->
        prefs[Keys.DAILY_DISCOVERY_LESSON_ID] ?: DEFAULT_DAILY_DISCOVERY_ID
    }

    /** Epoch day the current catalog arrived; Daily Discovery rotates forward from here. */
    val dailyDiscoverySetOnFlow: Flow<Long> = context.gotMindDataStore.data.map { prefs ->
        prefs[Keys.DAILY_DISCOVERY_SET_ON] ?: SEED_EPOCH_DAY
    }

    val allInterestsFlow: Flow<List<String>> = context.gotMindDataStore.data.map { prefs ->
        val raw = prefs[Keys.ALL_INTERESTS_ORDERED]
        if (raw.isNullOrBlank()) {
            DEFAULT_INTERESTS
        } else {
            raw.split('|').map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { DEFAULT_INTERESTS }
        }
    }

    suspend fun updateCatalogMetadata(
        bundleVersion: Int,
        dailyDiscoveryLessonId: String,
        allInterests: List<String>
    ) {
        context.gotMindDataStore.edit { prefs ->
            prefs[Keys.SYNCED_BUNDLE_VERSION] = bundleVersion
            prefs[Keys.DAILY_DISCOVERY_LESSON_ID] = dailyDiscoveryLessonId
            prefs[Keys.DAILY_DISCOVERY_SET_ON] = LocalDate.now().toEpochDay()
            if (allInterests.isNotEmpty()) {
                prefs[Keys.ALL_INTERESTS_ORDERED] = allInterests.joinToString("|")
            }
        }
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

    companion object {
        const val DEFAULT_DAILY_DISCOVERY_ID: String = "ocean_tides"
        private val SEED_EPOCH_DAY: Long = LocalDate.of(2026, 12, 21).toEpochDay()
        val DEFAULT_INTERESTS: List<String> = listOf(
            "Science",
            "History",
            "Nature",
            "Psychology",
            "Technology",
            "Culture"
        )
    }
}
