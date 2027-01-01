package com.zoewave.probase.goswift.mobile.shots.ui

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Duration
import com.zoewave.probase.goswift.data.caffeine.PharmacokineticConfig
import com.zoewave.probase.goswift.data.caffeine.EveningCurfew
import com.zoewave.probase.goswift.data.caffeine.CaffeineIntakeRecord
import com.zoewave.probase.goswift.data.caffeine.CaffeineDecayEngine
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

data class AddShotUiState(
    val mg: String = "63",
    val sourceName: String = "Espresso",
    val halfLifeHours: Double = 5.0,
    val microdoseQuantumMg: Int = 15,
    val dailyLimitMg: Double = 400.0,
    val todayShots: List<CaffeineShot> = emptyList(),
    val lastLoggedMessage: String? = null,
    /** Set when the Evening Curfew setting is on and the drink being entered would break it. */
    val curfewNote: String? = null
)

sealed interface AddShotUiEvent {
    data class MgChanged(val value: String) : AddShotUiEvent
    data class SourceChanged(val value: String) : AddShotUiEvent
    data class SelectPreset(val sourceName: String, val mg: Int) : AddShotUiEvent
    data class DeleteShot(val id: String) : AddShotUiEvent
    object SaveShot : AddShotUiEvent
    object ClearMessage : AddShotUiEvent
}

@HiltViewModel
class AddShotViewModel @Inject constructor(
    private val repository: ShotRepository,
    private val preferencesRepository: PreferencesRepository,
    private val nutritionRepository: NutritionRepository,
    private val decayEngine: CaffeineDecayEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddShotUiState())
    val uiState: StateFlow<AddShotUiState> = _uiState.asStateFlow()

    init {
        observeCurfew()
        viewModelScope.launch {
            preferencesRepository.dailyLimitMg.collect { limit -> _uiState.update { it.copy(dailyLimitMg = limit) } }
        }
        viewModelScope.launch {
            combine(
                repository.getAllShots(),
                preferencesRepository.halfLifeHours,
                preferencesRepository.microdoseQuantumMg
            ) { shots, halfLife, quantum ->
                val zoneId = ZoneId.systemDefault()
                val today = LocalDate.now(zoneId)
                val todayShots = shots.filter {
                    !it.isPlanned && Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate() == today
                }
                Triple(todayShots, halfLife, quantum.toInt())
            }.collect { (todayShots, halfLife, quantum) ->
                _uiState.update {
                    it.copy(
                        todayShots = todayShots,
                        halfLifeHours = halfLife,
                        microdoseQuantumMg = quantum
                    )
                }
            }
        }
    }

    private fun observeCurfew() {
        viewModelScope.launch {
            combine(
                repository.getAllShots(),
                preferencesRepository.halfLifeHours,
                preferencesRepository.sleepThresholdMg,
                preferencesRepository.curfewEnabled,
                _uiState.map { it.mg.toIntOrNull() ?: 0 }.distinctUntilChanged()
            ) { shots, halfLifeHours, sleepThresholdMg, curfewEnabled, mg ->
                if (!curfewEnabled || mg !in 1..600) return@combine null
                val zoneId = ZoneId.systemDefault()
                val drink = CaffeineIntakeRecord("new-drink", Instant.now(), mg.toDouble(), "New drink")
                val records = shots.map {
                    CaffeineIntakeRecord(
                        it.id, Instant.ofEpochMilli(it.timestamp), it.mg.toDouble(), it.sourceName, it.isPlanned
                    )
                }
                val config = PharmacokineticConfig(
                    halfLife = Duration.ofMinutes((halfLifeHours * 60.0).toLong().coerceAtLeast(1L)),
                    sleepThresholdMg = sleepThresholdMg
                )
                EveningCurfew.mgOverThreshold(drink, records, config, zoneId, decayEngine)
                    ?.let { curfewNoteText(it, sleepThresholdMg, drink.timestamp, zoneId) }
            }.collect { note -> _uiState.update { it.copy(curfewNote = note) } }
        }
    }

    fun onEvent(event: AddShotUiEvent) {
        when (event) {
            is AddShotUiEvent.MgChanged -> {
                val clean = event.value.filter { it.isDigit() }.take(3)
                _uiState.update { it.copy(mg = clean) }
            }
            is AddShotUiEvent.SourceChanged -> {
                _uiState.update { it.copy(sourceName = event.value.take(40)) }
            }
            is AddShotUiEvent.SelectPreset -> {
                _uiState.update { it.copy(sourceName = event.sourceName, mg = event.mg.toString()) }
            }
            is AddShotUiEvent.DeleteShot -> {
                viewModelScope.launch {
                    repository.deleteShot(event.id)
                }
            }
            AddShotUiEvent.SaveShot -> saveShot()
            AddShotUiEvent.ClearMessage -> _uiState.update { it.copy(lastLoggedMessage = null) }
        }
    }

    private fun saveShot() {
        val mgValue = _uiState.value.mg.toIntOrNull() ?: 0
        if (mgValue !in 1..600) return
        val source = _uiState.value.sourceName.ifBlank { "Custom Dose" }
        val now = Instant.now()
        val shot = CaffeineShot(
            id = UUID.randomUUID().toString(),
            mg = mgValue,
            timestamp = now.toEpochMilli(),
            sourceName = source,
            isPlanned = false
        )
        viewModelScope.launch {
            repository.addShot(shot)
            nutritionRepository.addCaffeineRecord(
                amountMg = mgValue.toDouble(),
                sourceName = source,
                timestamp = now
            )
            _uiState.update { it.copy(lastLoggedMessage = "Logged ${mgValue}mg ($source)") }
        }
    }
}
