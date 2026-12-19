package com.zoewave.probase.gotmind.data.audio

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AudioEngineType {
    NONE,
    ZEN,
    TEA
}

@Singleton
class GotMindAudioCoordinator @Inject constructor() {
    private val _activeEngine = MutableStateFlow(AudioEngineType.NONE)
    val activeEngine: StateFlow<AudioEngineType> = _activeEngine.asStateFlow()

    private var zenStopCallback: (() -> Unit)? = null
    private var teaStopCallback: (() -> Unit)? = null

    fun registerZenEngine(stopCallback: () -> Unit) {
        zenStopCallback = stopCallback
    }

    fun registerTeaEngine(stopCallback: () -> Unit) {
        teaStopCallback = stopCallback
    }

    fun notifyZenEngineStarted() {
        if (_activeEngine.value == AudioEngineType.TEA) {
            teaStopCallback?.invoke()
        }
        _activeEngine.update { AudioEngineType.ZEN }
    }

    fun notifyTeaEngineStarted() {
        if (_activeEngine.value == AudioEngineType.ZEN) {
            zenStopCallback?.invoke()
        }
        _activeEngine.update { AudioEngineType.TEA }
    }

    fun notifyEngineStopped(engineType: AudioEngineType) {
        _activeEngine.update { current ->
            if (current == engineType) AudioEngineType.NONE else current
        }
    }
}