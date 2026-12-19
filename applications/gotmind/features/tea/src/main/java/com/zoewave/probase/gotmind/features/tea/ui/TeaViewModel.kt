package com.zoewave.probase.gotmind.features.tea.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.gotmind.data.repository.TeaPreferencesRepository
import com.zoewave.probase.gotmind.data.repository.ZenSessionHistoryRepository
import com.zoewave.probase.gotmind.features.tea.audio.TeaAudioController
import com.zoewave.probase.gotmind.model.RitualStage
import com.zoewave.probase.gotmind.model.SeasonalRitual
import com.zoewave.probase.gotmind.model.TeaContentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TeaUiState(
    val selectedStageIndex: Int = 0,
    val selectedSeasonId: String = "spring",
    val activeSessionSeasonId: String? = null,
    val sessionStepIndex: Int = 0,
    val remainingSeconds: Int = TeaContentRepository.ritualStages.first().defaultSeconds,
    val totalStageSeconds: Int = TeaContentRepository.ritualStages.first().defaultSeconds,
    val isTimerRunning: Boolean = false,
    val checkedMicroSteps: Set<String> = emptySet(),
    val kettleSoundEnabled: Boolean = true,
    val isKettlePlaying: Boolean = false,
    val chimeEnabled: Boolean = true,
    val completedRitualsCount: Int = 0,
    val utensilServings: Int = 1,
    val expandedUtensilId: String? = null,
) {
    val stages: List<RitualStage> get() = TeaContentRepository.ritualStages
    val seasons: List<SeasonalRitual> get() = TeaContentRepository.seasonalRituals
    val currentOverviewStage: RitualStage get() = stages[selectedStageIndex]
    val selectedSeason: SeasonalRitual
        get() = TeaContentRepository.seasonById(selectedSeasonId) ?: seasons.first()
    val activeSessionSeason: SeasonalRitual?
        get() = TeaContentRepository.seasonById(activeSessionSeasonId)
    val isSessionComplete: Boolean get() = sessionStepIndex >= stages.size
    val currentSessionStage: RitualStage
        get() = stages[sessionStepIndex.coerceIn(0, stages.lastIndex)]
    val sessionTitle: String
        get() = activeSessionSeason?.name ?: "The Quiet Bowl"
    val sessionTotalMinutes: Int
        get() = activeSessionSeason?.durationMinutes ?: 12
    val formattedRemainingTime: String
        get() {
            val clamped = remainingSeconds.coerceAtLeast(0)
            val mins = clamped / 60
            val secs = clamped % 60
            return "%02d:%02d".format(mins, secs)
        }
}

@HiltViewModel
class TeaViewModel @Inject constructor(
    private val preferencesRepository: TeaPreferencesRepository,
    private val zenSessionHistoryRepository: ZenSessionHistoryRepository,
    private val audioController: TeaAudioController,
    private val analyticsHelper: com.zoewave.probase.gotmind.analytics.FirebaseAnalyticsHelper
) : ViewModel() {

    private var timerJob: Job? = null

    private val _uiState = MutableStateFlow(TeaUiState())
    val uiState: StateFlow<TeaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        kettleSoundEnabled = prefs.kettleSoundEnabled,
                        chimeEnabled = prefs.chimeEnabled,
                        completedRitualsCount = prefs.completedRitualsCount,
                    )
                }
            }
        }
    }

    // Screen 1: Tea Ceremony stage preview controls
    fun selectOverviewStage(index: Int) {
        val safeIndex = index.coerceIn(0, TeaContentRepository.ritualStages.lastIndex)
        _uiState.update { it.copy(selectedStageIndex = safeIndex) }
    }

    fun nextOverviewStage() {
        _uiState.update { state ->
            state.copy(selectedStageIndex = (state.selectedStageIndex + 1) % state.stages.size)
        }
    }

    fun prevOverviewStage() {
        _uiState.update { state ->
            val size = state.stages.size
            state.copy(selectedStageIndex = (state.selectedStageIndex - 1 + size) % size)
        }
    }

    fun toggleKettleSound() {
        val newEnabled = !_uiState.value.kettleSoundEnabled
        _uiState.update { it.copy(kettleSoundEnabled = newEnabled, isKettlePlaying = newEnabled) }
        audioController.setKettleRunning(newEnabled)
        viewModelScope.launch {
            preferencesRepository.setKettleSoundEnabled(newEnabled)
        }
    }

    fun onAppBackground() {
        audioController.setKettleRunning(false)
        _uiState.update { it.copy(isKettlePlaying = false) }
    }

    // Screen 2: Seasonal Rituals
    fun selectSeason(seasonId: String) {
        _uiState.update { it.copy(selectedSeasonId = seasonId) }
    }

    // Screen 3: Step-by-step ritual session
    fun startSession(seasonId: String? = null) {
        stopTimer()
        val stageSeconds = durationSecondsForStage(stageIndex = 0, seasonId = seasonId)
        _uiState.update {
            it.copy(
                activeSessionSeasonId = seasonId,
                sessionStepIndex = 0,
                remainingSeconds = stageSeconds,
                totalStageSeconds = stageSeconds,
                isTimerRunning = false,
                checkedMicroSteps = emptySet(),
            )
        }
        analyticsHelper.logEvent(com.zoewave.probase.gotmind.analytics.AnalyticsEvent(type = "tea_session_start"))
    }

    fun toggleTimer() {
        val state = _uiState.value
        if (state.isSessionComplete) return
        if (state.isTimerRunning) {
            stopTimer()
        } else {
            if (state.remainingSeconds == 0) {
                resetCurrentStepTimer()
            }
            startTimerLoop()
        }
    }

    fun resetCurrentStepTimer() {
        stopTimer()
        val state = _uiState.value
        val seconds = durationSecondsForStage(state.sessionStepIndex, state.activeSessionSeasonId)
        _uiState.update {
            it.copy(
                remainingSeconds = seconds,
                totalStageSeconds = seconds,
                isTimerRunning = false,
            )
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        _uiState.update { it.copy(isTimerRunning = true) }
        timerJob = viewModelScope.launch {
            while (_uiState.value.remainingSeconds > 0 && _uiState.value.isTimerRunning) {
                delay(1000L)
                _uiState.update { current ->
                    current.copy(remainingSeconds = (current.remainingSeconds - 1).coerceAtLeast(0))
                }
            }
            if (_uiState.value.remainingSeconds == 0 && _uiState.value.isTimerRunning) {
                _uiState.update { it.copy(isTimerRunning = false) }
                if (_uiState.value.chimeEnabled) {
                    val isFinal = _uiState.value.sessionStepIndex == _uiState.value.stages.lastIndex
                    audioController.playChime(isCompletion = isFinal)
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(isTimerRunning = false) }
    }

    fun nextSessionStep() {
        stopTimer()
        val current = _uiState.value
        if (current.sessionStepIndex < current.stages.lastIndex) {
            val nextIdx = current.sessionStepIndex + 1
            val nextSeconds = durationSecondsForStage(nextIdx, current.activeSessionSeasonId)
            _uiState.update {
                it.copy(
                    sessionStepIndex = nextIdx,
                    remainingSeconds = nextSeconds,
                    totalStageSeconds = nextSeconds,
                )
            }
            if (current.chimeEnabled) {
                audioController.playChime(isCompletion = false)
            }
        } else if (current.sessionStepIndex == current.stages.lastIndex) {
            _uiState.update {
                it.copy(
                    sessionStepIndex = current.stages.size,
                    completedRitualsCount = it.completedRitualsCount + 1,
                )
            }
            if (current.chimeEnabled) {
                audioController.playChime(isCompletion = true)
            }
            analyticsHelper.logEvent(com.zoewave.probase.gotmind.analytics.AnalyticsEvent(type = "tea_session_complete"))
            viewModelScope.launch {
                val totalMinutes = (current.stages.size * 2) // Roughly 8 mins or actual duration
                zenSessionHistoryRepository.recordSession(
                    title = current.activeSessionSeason?.name ?: "Zen Tea Ceremony",
                    categoryLabel = "Zen Tea",
                    durationMinutes = totalMinutes
                )
                preferencesRepository.incrementCompletedRituals()
            }
        }
    }

    fun prevSessionStep() {
        stopTimer()
        val current = _uiState.value
        if (current.sessionStepIndex > 0) {
            val prevIdx = (current.sessionStepIndex - 1).coerceAtMost(current.stages.lastIndex)
            val prevSeconds = durationSecondsForStage(prevIdx, current.activeSessionSeasonId)
            _uiState.update {
                it.copy(
                    sessionStepIndex = prevIdx,
                    remainingSeconds = prevSeconds,
                    totalStageSeconds = prevSeconds,
                )
            }
        }
    }

    fun restartSession() {
        startSession(_uiState.value.activeSessionSeasonId)
    }

    fun toggleMicroStep(stageIndex: Int, stepIdx: Int) {
        val key = "$stageIndex:$stepIdx"
        _uiState.update { state ->
            val updated = if (key in state.checkedMicroSteps) {
                state.checkedMicroSteps - key
            } else {
                state.checkedMicroSteps + key
            }
            state.copy(checkedMicroSteps = updated)
        }
    }

    fun toggleChime() {
        val newEnabled = !_uiState.value.chimeEnabled
        _uiState.update { it.copy(chimeEnabled = newEnabled) }
        if (newEnabled) {
            audioController.playChime(isCompletion = false)
        }
        viewModelScope.launch {
            preferencesRepository.setChimeEnabled(newEnabled)
        }
    }

    // Screen 4: Tea & Utensils
    fun setUtensilServings(servings: Int) {
        _uiState.update { it.copy(utensilServings = servings.coerceIn(1, 2)) }
    }

    fun toggleUtensilExpanded(utensilId: String) {
        _uiState.update { state ->
            state.copy(expandedUtensilId = if (state.expandedUtensilId == utensilId) null else utensilId)
        }
    }

    private fun durationSecondsForStage(stageIndex: Int, seasonId: String?): Int {
        val safeIdx = stageIndex.coerceIn(0, TeaContentRepository.ritualStages.lastIndex)
        val season = TeaContentRepository.seasonById(seasonId)
        val minutes = season?.stageDurationsMinutes?.getOrNull(safeIdx)
            ?: TeaContentRepository.ritualStages[safeIdx].durationMinutes
        return minutes * 60
    }

    override fun onCleared() {
        stopTimer()
        audioController.release()
        super.onCleared()
    }
}
