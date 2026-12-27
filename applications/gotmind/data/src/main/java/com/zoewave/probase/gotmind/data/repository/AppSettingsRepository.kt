package com.zoewave.probase.gotmind.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zoewave.probase.gotmind.model.AppTheme
import com.zoewave.probase.gotmind.model.ColorPalette
import com.zoewave.probase.gotmind.model.ThemeSettings
import com.zoewave.probase.gotmind.model.GameSettings
import com.zoewave.probase.gotmind.model.MemBloxEngineType
import com.zoewave.probase.gotmind.model.MindWaveMode
import com.zoewave.probase.gotmind.model.NodeShape
import com.zoewave.probase.gotmind.model.InstrumentType
import com.zoewave.probase.gotmind.data.di.GotMindDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface AppSettingsRepository {
    val themeSettingsFlow: Flow<ThemeSettings>
    val gameSettingsFlow: Flow<GameSettings>
    
    suspend fun saveTheme(theme: AppTheme)
    suspend fun savePalette(palette: ColorPalette)
    
    suspend fun saveMemBloxEngineType(type: MemBloxEngineType)
    suspend fun saveMemBloxSpeed(speed: Float)
    suspend fun saveMemBloxDropHeight(height: Int)
    suspend fun saveMemBloxDropDuration(durationMillis: Int)
    suspend fun saveHapticsEnabled(enabled: Boolean)
    suspend fun saveSoundEnabled(enabled: Boolean)
    suspend fun saveMindWaveMode(mode: MindWaveMode)
    suspend fun saveMindWaveNodeShape(shape: NodeShape)
    suspend fun saveInstrumentType(type: InstrumentType)
    suspend fun saveSongMasterEnabled(enabled: Boolean)
    
    val zenStatsFlow: Flow<com.zoewave.probase.gotmind.model.ZenStats>
    suspend fun addMindfulMinutes(minutes: Int)
    
    // Zen Quiet Time & Progress preferences
    val quietStartingBellFlow: Flow<Boolean>
    val quietEndingBellFlow: Flow<Boolean>
    val quietBackgroundSoundFlow: Flow<String>
    val quietSilentModeFlow: Flow<Boolean>
    val quietScreenDimmingFlow: Flow<Boolean>
    val weeklyGoalTargetFlow: Flow<Int>
    val dailyReminderEnabledFlow: Flow<Boolean>
    val breathingAudioEnabledFlow: Flow<Boolean>

    suspend fun setQuietStartingBell(enabled: Boolean)
    suspend fun setQuietEndingBell(enabled: Boolean)
    suspend fun setQuietBackgroundSound(sound: String)
    suspend fun setQuietSilentMode(enabled: Boolean)
    suspend fun setQuietScreenDimming(enabled: Boolean)
    suspend fun setWeeklyGoalTarget(target: Int)
    suspend fun setDailyReminder(enabled: Boolean)
    suspend fun setBreathingAudioEnabled(enabled: Boolean)
}

@Singleton
class AppSettingsRepositoryImpl @Inject constructor(
    @GotMindDataStore private val dataStore: DataStore<Preferences>
) : AppSettingsRepository {

    private val THEME_KEY = stringPreferencesKey("app_theme")
    private val PALETTE_KEY = stringPreferencesKey("color_palette")

    private val MB_ENGINE_KEY = stringPreferencesKey("mb_engine_type")
    private val MB_SPEED_KEY = floatPreferencesKey("mb_game_speed")
    private val MB_HEIGHT_KEY = intPreferencesKey("mb_drop_height")
    private val MB_DURATION_KEY = intPreferencesKey("mb_drop_duration")
    private val HAPTICS_KEY = booleanPreferencesKey("haptics_enabled")
    private val SOUND_KEY = booleanPreferencesKey("sound_enabled")
    private val MW_MODE_KEY = stringPreferencesKey("mw_mode")
    private val MW_SHAPE_KEY = stringPreferencesKey("mw_node_shape")
    private val MW_INSTRUMENT_KEY = stringPreferencesKey("mw_instrument")
    private val MW_SONG_MASTER_KEY = booleanPreferencesKey("mw_song_master")

    override val themeSettingsFlow: Flow<ThemeSettings> = dataStore.data.map { preferences ->
        ThemeSettings(
            theme = runCatching { AppTheme.valueOf(preferences[THEME_KEY] ?: "") }.getOrDefault(AppTheme.SYSTEM),
            palette = runCatching { ColorPalette.valueOf(preferences[PALETTE_KEY] ?: "") }.getOrDefault(ColorPalette.DEFAULT)
        )
    }

    override val gameSettingsFlow: Flow<GameSettings> = dataStore.data.map { preferences ->
        GameSettings(
            engineType = runCatching { MemBloxEngineType.valueOf(preferences[MB_ENGINE_KEY] ?: "") }.getOrDefault(MemBloxEngineType.STATIC),
            gameSpeed = preferences[MB_SPEED_KEY] ?: 1.0f,
            dropHeight = preferences[MB_HEIGHT_KEY] ?: 5,
            dropDurationMillis = preferences[MB_DURATION_KEY] ?: 3000,
            hapticsEnabled = preferences[HAPTICS_KEY] ?: true,
            soundEnabled = preferences[SOUND_KEY] ?: true,
            mindWaveMode = runCatching { MindWaveMode.valueOf(preferences[MW_MODE_KEY] ?: "") }.getOrDefault(MindWaveMode.CLASSIC),
            mindWaveNodeShape = runCatching { NodeShape.valueOf(preferences[MW_SHAPE_KEY] ?: "") }.getOrDefault(NodeShape.CIRCLE),
            instrumentType = runCatching { InstrumentType.valueOf(preferences[MW_INSTRUMENT_KEY] ?: "") }.getOrDefault(InstrumentType.CLEAN_SYNTH),
            songMasterEnabled = preferences[MW_SONG_MASTER_KEY] ?: false
        )
    }

    override suspend fun saveTheme(theme: AppTheme) {
        dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
        }
    }

    override suspend fun savePalette(palette: ColorPalette) {
        dataStore.edit { preferences ->
            preferences[PALETTE_KEY] = palette.name
        }
    }

    override suspend fun saveMemBloxEngineType(type: MemBloxEngineType) {
        dataStore.edit { preferences ->
            preferences[MB_ENGINE_KEY] = type.name
        }
    }

    override suspend fun saveMemBloxSpeed(speed: Float) {
        dataStore.edit { preferences ->
            preferences[MB_SPEED_KEY] = speed
        }
    }

    override suspend fun saveMemBloxDropHeight(height: Int) {
        dataStore.edit { preferences ->
            preferences[MB_HEIGHT_KEY] = height
        }
    }

    override suspend fun saveMemBloxDropDuration(durationMillis: Int) {
        dataStore.edit { preferences ->
            preferences[MB_DURATION_KEY] = durationMillis
        }
    }

    override suspend fun saveHapticsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[HAPTICS_KEY] = enabled
        }
    }

    override suspend fun saveSoundEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SOUND_KEY] = enabled
        }
    }

    override suspend fun saveMindWaveMode(mode: MindWaveMode) {
        dataStore.edit { preferences ->
            preferences[MW_MODE_KEY] = mode.name
        }
    }

    override suspend fun saveMindWaveNodeShape(shape: NodeShape) {
        dataStore.edit { preferences ->
            preferences[MW_SHAPE_KEY] = shape.name
        }
    }

    override suspend fun saveInstrumentType(type: InstrumentType) {
        dataStore.edit { preferences ->
            preferences[MW_INSTRUMENT_KEY] = type.name
        }
    }

    override suspend fun saveSongMasterEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[MW_SONG_MASTER_KEY] = enabled
        }
    }

    private val ZEN_MINUTES_KEY = intPreferencesKey("zen_total_minutes")
    private val ZEN_STREAK_KEY = intPreferencesKey("zen_current_streak")
    private val ZEN_LAST_SESSION_KEY = androidx.datastore.preferences.core.longPreferencesKey("zen_last_session")

    override val zenStatsFlow: Flow<com.zoewave.probase.gotmind.model.ZenStats> = dataStore.data.map { preferences ->
        com.zoewave.probase.gotmind.model.ZenStats(
            totalMindfulMinutes = preferences[ZEN_MINUTES_KEY] ?: 0,
            currentStreak = preferences[ZEN_STREAK_KEY] ?: 0,
            lastSessionTimestamp = preferences[ZEN_LAST_SESSION_KEY] ?: 0L
        )
    }

    override suspend fun addMindfulMinutes(minutes: Int) {
        dataStore.edit { preferences ->
            val currentTotal = preferences[ZEN_MINUTES_KEY] ?: 0
            preferences[ZEN_MINUTES_KEY] = currentTotal + minutes

            val lastSession = preferences[ZEN_LAST_SESSION_KEY] ?: 0L
            val currentStreak = preferences[ZEN_STREAK_KEY] ?: 0
            val now = System.currentTimeMillis()

            // Calculate streak (simple 24-hour based logic for this example)
            val dayInMillis = 24 * 60 * 60 * 1000L
            val timeSinceLastSession = now - lastSession

            if (timeSinceLastSession > dayInMillis * 2) {
                // Streak broken
                preferences[ZEN_STREAK_KEY] = 1
            } else if (timeSinceLastSession > dayInMillis) {
                // Streak continues
                preferences[ZEN_STREAK_KEY] = currentStreak + 1
            } else if (lastSession == 0L) {
                // First session
                preferences[ZEN_STREAK_KEY] = 1
            }
            
            preferences[ZEN_LAST_SESSION_KEY] = now
        }
    }

    private val QUIET_START_BELL = booleanPreferencesKey("quiet_start_bell")
    private val QUIET_END_BELL = booleanPreferencesKey("quiet_end_bell")
    private val QUIET_BG_SOUND = stringPreferencesKey("quiet_bg_sound")
    private val QUIET_SILENT_MODE = booleanPreferencesKey("quiet_silent_mode")
    private val QUIET_DIMMING = booleanPreferencesKey("quiet_dimming")
    private val WEEKLY_GOAL = intPreferencesKey("zen_weekly_goal")
    private val DAILY_REMINDER = booleanPreferencesKey("zen_daily_reminder")
    private val BREATHING_AUDIO = booleanPreferencesKey("zen_breathing_audio")

    override val quietStartingBellFlow: Flow<Boolean> = dataStore.data.map { it[QUIET_START_BELL] ?: true }
    override val quietEndingBellFlow: Flow<Boolean> = dataStore.data.map { it[QUIET_END_BELL] ?: true }
    override val quietBackgroundSoundFlow: Flow<String> = dataStore.data.map { it[QUIET_BG_SOUND] ?: "None" }
    override val quietSilentModeFlow: Flow<Boolean> = dataStore.data.map { it[QUIET_SILENT_MODE] ?: false }
    override val quietScreenDimmingFlow: Flow<Boolean> = dataStore.data.map { it[QUIET_DIMMING] ?: false }
    override val weeklyGoalTargetFlow: Flow<Int> = dataStore.data.map { it[WEEKLY_GOAL] ?: 3 }
    override val dailyReminderEnabledFlow: Flow<Boolean> = dataStore.data.map { it[DAILY_REMINDER] ?: true }
    override val breathingAudioEnabledFlow: Flow<Boolean> = dataStore.data.map { it[BREATHING_AUDIO] ?: true }

    override suspend fun setQuietStartingBell(enabled: Boolean) { dataStore.edit { it[QUIET_START_BELL] = enabled } }
    override suspend fun setQuietEndingBell(enabled: Boolean) { dataStore.edit { it[QUIET_END_BELL] = enabled } }
    override suspend fun setQuietBackgroundSound(sound: String) { dataStore.edit { it[QUIET_BG_SOUND] = sound } }
    override suspend fun setQuietSilentMode(enabled: Boolean) { dataStore.edit { it[QUIET_SILENT_MODE] = enabled } }
    override suspend fun setQuietScreenDimming(enabled: Boolean) { dataStore.edit { it[QUIET_DIMMING] = enabled } }
    override suspend fun setWeeklyGoalTarget(target: Int) { dataStore.edit { it[WEEKLY_GOAL] = target } }
    override suspend fun setDailyReminder(enabled: Boolean) { dataStore.edit { it[DAILY_REMINDER] = enabled } }
    override suspend fun setBreathingAudioEnabled(enabled: Boolean) { dataStore.edit { it[BREATHING_AUDIO] = enabled } }
}
