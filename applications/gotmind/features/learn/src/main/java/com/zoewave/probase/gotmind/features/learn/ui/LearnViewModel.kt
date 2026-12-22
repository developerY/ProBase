package com.zoewave.probase.gotmind.features.learn.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.gotmind.analytics.AnalyticsEvent
import com.zoewave.probase.gotmind.analytics.FirebaseAnalyticsHelper
import com.zoewave.probase.gotmind.data.repository.LearnPreferencesRepository
import com.zoewave.probase.gotmind.data.repository.LearnSyncOutcome
import com.zoewave.probase.gotmind.data.repository.LearnSyncRepository
import com.zoewave.probase.gotmind.features.learn.audio.LearnAmbientAudioController
import com.zoewave.probase.gotmind.model.learn.GotMindPillar
import com.zoewave.probase.gotmind.model.learn.LearnCrossword
import com.zoewave.probase.gotmind.model.learn.LearnDailyWord
import com.zoewave.probase.gotmind.model.learn.LearnLesson
import com.zoewave.probase.gotmind.model.learn.LearnPath
import com.zoewave.probase.gotmind.model.learn.LearnSoundscape
import com.zoewave.probase.gotmind.model.learn.LearnSubjectCategory
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState
import com.zoewave.probase.gotmind.model.learn.LearnVocabularyWord
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LearnViewModel @Inject constructor(
    private val syncRepository: LearnSyncRepository,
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

    val subjects: StateFlow<List<LearnSubjectCategory>> = syncRepository.subjectsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val paths: StateFlow<List<LearnPath>> = syncRepository.pathsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val lessons: StateFlow<List<LearnLesson>> = syncRepository.lessonsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val dailyWords: StateFlow<List<LearnDailyWord>> = syncRepository.dailyWordsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val vocabularyWords: StateFlow<List<LearnVocabularyWord>> = syncRepository.vocabularyWordsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val wordOfTheDay: StateFlow<LearnVocabularyWord?> = syncRepository.wordOfTheDayFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val crosswords: StateFlow<List<LearnCrossword>> = syncRepository.crosswordsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val dailyDiscoveryLesson: StateFlow<LearnLesson?> = syncRepository.dailyDiscoveryLessonFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val allInterests: StateFlow<List<String>> = syncRepository.allInterestsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LearnPreferencesRepository.DEFAULT_INTERESTS
        )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isOfflineCached = MutableStateFlow(false)
    val isOfflineCached: StateFlow<Boolean> = _isOfflineCached.asStateFlow()

    private val _activePillar = MutableStateFlow(GotMindPillar.LEARN)
    val activePillar: StateFlow<GotMindPillar> = _activePillar.asStateFlow()

    private val _challengeSelectedIndex = MutableStateFlow<Int?>(null)
    val challengeSelectedIndex: StateFlow<Int?> = _challengeSelectedIndex.asStateFlow()

    private val _activeSoundscapeId = MutableStateFlow<String?>(null)
    val activeSoundscapeId: StateFlow<String?> = _activeSoundscapeId.asStateFlow()

    private val _isPlayingSound = MutableStateFlow(false)
    val isPlayingSound: StateFlow<Boolean> = _isPlayingSound.asStateFlow()

    init {
        refreshCatalog(force = false)
    }

    fun refreshCatalog(force: Boolean = false) {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                syncRepository.ensureSeededIfEmpty()
                when (syncRepository.syncIfNeeded(force = force)) {
                    is LearnSyncOutcome.UpToDate,
                    is LearnSyncOutcome.Updated -> _isOfflineCached.value = false
                    is LearnSyncOutcome.Failed -> _isOfflineCached.value = true
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun findLessonById(lessonId: String?): LearnLesson? {
        val currentLessons = lessons.value
        return currentLessons.find { it.id == lessonId }
            ?: dailyDiscoveryLesson.value
            ?: currentLessons.firstOrNull()
    }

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
            analyticsHelper.logEvent(AnalyticsEvent(type = "learn_lesson_complete"))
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
