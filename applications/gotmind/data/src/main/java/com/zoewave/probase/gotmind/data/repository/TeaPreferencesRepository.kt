package com.zoewave.probase.gotmind.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.teaDataStore: DataStore<Preferences> by preferencesDataStore(name = "quiet_bowl_prefs")

data class TeaPreferences(
    val kettleSoundEnabled: Boolean = true,
    val chimeEnabled: Boolean = true,
    val completedRitualsCount: Int = 0,
)

@Singleton
class TeaPreferencesRepository @Inject constructor(@ApplicationContext private val context: Context) {

    private object Keys {
        val KETTLE_SOUND = booleanPreferencesKey("kettle_sound_enabled")
        val CHIME = booleanPreferencesKey("chime_enabled")
        val COMPLETED_COUNT = intPreferencesKey("completed_rituals_count")
    }

    val preferences: Flow<TeaPreferences> = context.teaDataStore.data.map { prefs ->
        TeaPreferences(
            kettleSoundEnabled = prefs[Keys.KETTLE_SOUND] ?: true,
            chimeEnabled = prefs[Keys.CHIME] ?: true,
            completedRitualsCount = prefs[Keys.COMPLETED_COUNT] ?: 0,
        )
    }

    suspend fun setKettleSoundEnabled(enabled: Boolean) {
        context.teaDataStore.edit { it[Keys.KETTLE_SOUND] = enabled }
    }

    suspend fun setChimeEnabled(enabled: Boolean) {
        context.teaDataStore.edit { it[Keys.CHIME] = enabled }
    }

    suspend fun incrementCompletedRituals() {
        context.teaDataStore.edit { prefs ->
            prefs[Keys.COMPLETED_COUNT] = (prefs[Keys.COMPLETED_COUNT] ?: 0) + 1
        }
    }
}
