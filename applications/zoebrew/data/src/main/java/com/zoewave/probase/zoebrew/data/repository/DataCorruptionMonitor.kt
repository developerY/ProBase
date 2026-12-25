package com.zoewave.probase.zoebrew.data.repository

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class StoredData {
    /** Stores, menu, rewards and lessons. Can be downloaded or seeded again. */
    CATALOG,

    /** Orders, cart, points, favorites and support requests. Exists only on this phone. */
    PERSONAL
}

@Singleton
class DataCorruptionMonitor @Inject constructor() {
    private val _unreadableDataFlow = MutableStateFlow<Set<StoredData>>(emptySet())
    val unreadableDataFlow: StateFlow<Set<StoredData>> = _unreadableDataFlow.asStateFlow()

    fun reportCorruption(e: Throwable, data: StoredData) {
        e.printStackTrace()
        _unreadableDataFlow.update { it + data }
    }

    fun markRepaired(data: StoredData) = _unreadableDataFlow.update { it - data }
}
