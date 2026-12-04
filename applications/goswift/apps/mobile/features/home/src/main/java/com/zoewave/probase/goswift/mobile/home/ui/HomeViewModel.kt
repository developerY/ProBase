package com.zoewave.probase.goswift.mobile.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.CaffeineDecayEngine
import com.zoewave.probase.goswift.data.caffeine.CaffeineIntakeRecord
import com.zoewave.probase.goswift.data.caffeine.PharmacokineticConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val decayEngine: CaffeineDecayEngine,
    private val shotRepository: ShotRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                shotRepository.getAllShots(),
                preferencesRepository.dailyLimitMg,
                preferencesRepository.halfLifeHours,
                preferencesRepository.sleepThresholdMg
            ) { shots, limit, halfLife, sleepThreshold ->
                val records = shots.map { shot ->
                    CaffeineIntakeRecord(
                        id = shot.id,
                        timestamp = Instant.ofEpochMilli(shot.timestamp),
                        amountMg = shot.mg.toDouble(),
                        sourceName = shot.sourceName,
                        isPlanned = shot.isPlanned
                    )
                }

                val config = PharmacokineticConfig(
                    halfLife = Duration.ofMinutes((halfLife * 60).toLong()),
                    dailyLimitMg = limit,
                    sleepThresholdMg = sleepThreshold
                )

                val snapshot = decayEngine.evaluateSnapshot(
                    records = records,
                    evaluationTime = Instant.now(),
                    userZoneId = ZoneId.systemDefault(),
                    config = config
                )

                snapshot.estimatedRemainingMg
            }.collect { remaining ->
                _uiState.update { it.copy(remainingMg = remaining) }
            }
        }
    }

    fun logIntake(amountMg: Double) {
        viewModelScope.launch {
            shotRepository.addShot(
                com.zoewave.probase.goswift.model.CaffeineShot(
                    id = UUID.randomUUID().toString(),
                    mg = amountMg.toInt(),
                    timestamp = Instant.now().toEpochMilli(),
                    sourceName = "Quick Log",
                    isPlanned = false
                )
            )
        }
    }

    fun logWaterIntake(amountMl: Double) {
        _uiState.update {
            it.copy(hydrationMl = (it.hydrationMl + amountMl).coerceAtMost(3000.0))
        }
    }
}
