package com.zoewave.probase.gotmind.features.calm.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.gotmind.data.repository.AppSettingsRepository
import com.zoewave.probase.gotmind.features.calm.audio.ZenAudioEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class BreathingPhase(val label: String, val durationMs: Long, val targetScale: Float) {
    INHALE("Inhale", 4000L, 1.0f),
    HOLD_FULL("Hold", 7000L, 1.0f),
    EXHALE("Exhale", 8000L, 0.4f),
    HOLD_EMPTY("Hold", 0L, 0.4f) // We skip this in 4-7-8 usually, but keep it for extensibility
}

data class BreathingState(
    val isActive: Boolean = false,
    val currentPhase: BreathingPhase = BreathingPhase.INHALE,
    val phaseProgress: Float = 0f,
    val timeRemainingSeconds: Int = 60,
    val targetScale: Float = 0.4f, // initial scale
    val completed: Boolean = false
)

@HiltViewModel
class BreathingViewModel @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository,
    private val audioEngine: ZenAudioEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(BreathingState())
    val uiState = _uiState.asStateFlow()

    private var breathingJob: Job? = null
    private var timerJob: Job? = null

    fun startSession(durationSeconds: Int = 60) {
        if (_uiState.value.isActive) return

        _uiState.update { it.copy(isActive = true, completed = false, timeRemainingSeconds = durationSeconds) }

        timerJob = viewModelScope.launch {
            while (_uiState.value.timeRemainingSeconds > 0) {
                delay(1000)
                _uiState.update { it.copy(timeRemainingSeconds = it.timeRemainingSeconds - 1) }
            }
            endSession(completedSuccessfully = true)
        }

        breathingJob = viewModelScope.launch {
            val phases = listOf(BreathingPhase.INHALE, BreathingPhase.HOLD_FULL, BreathingPhase.EXHALE)
            while (_uiState.value.isActive) {
                for (phase in phases) {
                    if (!_uiState.value.isActive) break

                    _uiState.update { it.copy(currentPhase = phase, targetScale = phase.targetScale) }

                    if (phase == BreathingPhase.INHALE) {
                        audioEngine.playBreathCue(isInhale = true)
                    } else if (phase == BreathingPhase.EXHALE) {
                        audioEngine.playBreathCue(isInhale = false)
                    }

                    // Simple progress reporting for the UI if needed
                    val steps = 20
                    val stepDelay = phase.durationMs / steps
                    for (i in 1..steps) {
                        delay(stepDelay)
                        if (!_uiState.value.isActive) break
                    }
                }
            }
        }
    }

    fun stopSession() {
        endSession(completedSuccessfully = false)
    }

    private fun endSession(completedSuccessfully: Boolean) {
        breathingJob?.cancel()
        timerJob?.cancel()
        _uiState.update { it.copy(isActive = false, completed = completedSuccessfully, targetScale = 0.4f) }

        if (completedSuccessfully) {
            viewModelScope.launch {
                // Add 1 mindful minute (since default is 60s)
                appSettingsRepository.addMindfulMinutes(1)
            }
        }
    }
}