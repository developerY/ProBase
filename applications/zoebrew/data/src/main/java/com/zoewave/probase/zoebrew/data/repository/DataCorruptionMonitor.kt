package com.zoewave.probase.zoebrew.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataCorruptionMonitor @Inject constructor() {
    private val _catalogCorruptionDetectedFlow = MutableStateFlow(false)
    val catalogCorruptionDetectedFlow: StateFlow<Boolean> = _catalogCorruptionDetectedFlow.asStateFlow()

    fun reportCorruption(e: Throwable) {
        e.printStackTrace()
        _catalogCorruptionDetectedFlow.value = true
    }
}
