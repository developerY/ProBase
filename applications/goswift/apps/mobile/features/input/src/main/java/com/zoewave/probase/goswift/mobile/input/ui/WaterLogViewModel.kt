package com.zoewave.probase.goswift.mobile.input.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt

data class WaterLogUiState(
    val totalMl: Int = 0,
    val targetMl: Int = 2400,
    val recentLogs: List<WaterLogItem> = emptyList()
) {
    val progress: Float get() = (totalMl.toFloat() / targetMl.coerceAtLeast(1)).coerceIn(0f, 1f)
}

data class WaterLogItem(val amountMl: Int, val timestamp: Instant)

@HiltViewModel
class WaterLogViewModel @Inject constructor(
    private val hydrationRepository: HydrationRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val refreshCount = MutableStateFlow(0)

    val uiState: StateFlow<WaterLogUiState> = combine(
        refreshCount,
        preferencesRepository.hydrationTargetMl,
        hydrationRepository.observeLocalLogCount() // also emits when a watch log arrives
    ) { _, targetMl, _ ->
        val zoneId = ZoneId.systemDefault()
        val startOfToday = LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant()
        val records = hydrationRepository.getHydrationRecords(startOfToday, Instant.now())
        WaterLogUiState(
            totalMl = records.sumOf { it.volume.inMilliliters }.roundToInt(),
            targetMl = targetMl,
            recentLogs = records
                .sortedByDescending { it.startTime }
                .map { WaterLogItem(it.volume.inMilliliters.roundToInt(), it.startTime) }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WaterLogUiState()
    )

    fun refresh() = refreshCount.update { it + 1 }

    fun logWater(amountMl: Int) {
        if (amountMl !in 1..MAX_ENTRY_ML) return
        viewModelScope.launch {
            hydrationRepository.addHydrationRecord(amountMl / 1000.0, Instant.now())
            refresh()
        }
    }

    companion object {
        const val MAX_ENTRY_ML = 3_000
    }
}
