package com.zoewave.probase.goswift.mobile.shots.ui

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
    val lastLoggedMessage: String? = null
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
    private val nutritionRepository: NutritionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddShotUiState())
    val uiState: StateFlow<AddShotUiState> = _uiState.asStateFlow()

    init {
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
