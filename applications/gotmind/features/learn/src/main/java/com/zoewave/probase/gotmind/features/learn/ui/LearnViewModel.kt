package com.zoewave.probase.gotmind.features.learn.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.gotmind.analytics.FirebaseAnalyticsHelper
import com.zoewave.probase.gotmind.data.catalog.LearnCatalog
import com.zoewave.probase.gotmind.data.repository.LearnPreferencesRepository
import com.zoewave.probase.gotmind.features.learn.audio.LearnAmbientAudioController
import com.zoewave.probase.gotmind.model.learn.GotMindPillar
import com.zoewave.probase.gotmind.model.learn.LearnSoundscape
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LearnViewModel @Inject constructor(
    private val store: LearnPreferencesRepository,
    private val soundPlayer: LearnAmbientAudioController,
    private val analyticsHelper: FirebaseAnalyticsHelper
) : ViewModel() {

    val userState: StateFlow<LearnUserLearningState> = store.userStateFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LearnUserLearningState()
        )

    private val _activePillar = MutableStateFlow(GotMindPillar.LEARN)
    val activePillar: StateFlow<GotMindPillar> = _activePillar.asStateFlow()

    private val _challengeSelectedIndex = MutableStateFlow<Int?>(null)
    val challengeSelectedIndex: StateFlow<Int?> = _challengeSelectedIndex.asStateFlow()

    private val _activeSoundscapeId = MutableStateFlow<String?>(null)
    val activeSoundscapeId: StateFlow<String?> = _activeSoundscapeId.asStateFlow()

    private val _isPlayingSound = MutableStateFlow(false)
    val isPlayingSound: StateFlow<Boolean> = _isPlayingSound.asStateFlow()

    fun selectPillar(pillar: GotMindPillar) {
        _activePillar.value = pillar
    }

    fun answerCuriosityChallenge(index: Int) {
        _challengeSelectedIndex.value = index
    }

    fun toggleBookmark(lessonId: String) {
        viewModelScope.launch {
            store.toggleBookmark(lessonId)
        }
    }

    fun markLessonCompleted(lessonId: String) {
        viewModelScope.launch {
            store.markLessonCompleted(lessonId)
            analyticsHelper.logEvent(com.zoewave.probase.gotmind.analytics.AnalyticsEvent(type = "learn_lesson_complete"))
        }
    }

    fun toggleSavedWord(wordId: String) {
        viewModelScope.launch {
            store.toggleSavedWord(wordId)
        }
    }

    fun toggleInterest(interest: String) {
        viewModelScope.launch {
            store.toggleInterest(interest)
        }
    }

    fun setOfflineDownloads(enabled: Boolean) {
        viewModelScope.launch {
            store.setOfflineDownloads(enabled)
        }
    }

    fun setAudioNarration(enabled: Boolean) {
        viewModelScope.launch {
            store.setAudioNarration(enabled)
        }
    }

    fun toggleSoundscape(soundscape: LearnSoundscape) {
        if (_activeSoundscapeId.value == soundscape.id && _isPlayingSound.value) {
            soundPlayer.stop()
            _isPlayingSound.value = false
        } else {
            _activeSoundscapeId.value = soundscape.id
            _isPlayingSound.value = true
            soundPlayer.play(soundscape, viewModelScope)
        }
    }

    fun stopSoundscape() {
        soundPlayer.stop()
        _isPlayingSound.value = false
    }

    override fun onCleared() {
        super.onCleared()
        soundPlayer.stop()
    }
}
