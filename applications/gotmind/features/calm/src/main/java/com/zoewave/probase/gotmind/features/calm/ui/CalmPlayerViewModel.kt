package com.zoewave.probase.gotmind.features.calm.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.gotmind.data.repository.AppSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CalmPlayerState(
    val title: String = "A Moment of Calm",
    val description: String = "Guided Meditation",
    val isPlaying: Boolean = false,
    val durationSeconds: Int = 300, // 5 mins
    val progressSeconds: Int = 0,
    val isFinished: Boolean = false
)

@HiltViewModel
class CalmPlayerViewModel @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalmPlayerState())
    val uiState = _uiState.asStateFlow()

    private var playbackJob: Job? = null

    fun togglePlayPause() {
        if (_uiState.value.isFinished) return

        val newIsPlaying = !_uiState.value.isPlaying
        _uiState.update { it.copy(isPlaying = newIsPlaying) }

        if (newIsPlaying) {
            playbackJob = viewModelScope.launch {
                while (_uiState.value.progressSeconds < _uiState.value.durationSeconds) {
                    delay(1000)
                    _uiState.update { it.copy(progressSeconds = it.progressSeconds + 1) }
                }
                finishSession()
            }
        } else {
            playbackJob?.cancel()
        }
    }

    private fun finishSession() {
        playbackJob?.cancel()
        _uiState.update { it.copy(isPlaying = false, isFinished = true) }

        // Log minutes completed
        viewModelScope.launch {
            val minutes = _uiState.value.progressSeconds / 60
            if (minutes > 0) {
                appSettingsRepository.addMindfulMinutes(minutes)
            }
        }
    }

    fun closePlayer() {
        playbackJob?.cancel()
        // Record partial if closed early
        viewModelScope.launch {
            val minutes = _uiState.value.progressSeconds / 60
            if (minutes > 0) {
                appSettingsRepository.addMindfulMinutes(minutes)
            }
        }
    }
}