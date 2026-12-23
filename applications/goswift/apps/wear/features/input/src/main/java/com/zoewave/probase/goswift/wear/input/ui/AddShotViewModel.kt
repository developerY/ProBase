package com.zoewave.probase.goswift.wear.input.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.util.UUID
import javax.inject.Inject

data class AddShotUiState(
    val mg: String = "20",
    val isSaving: Boolean = false,
    val isSuccess: Boolean = false
)

sealed interface AddShotUiEvent {
    data class MgChanged(val value: String) : AddShotUiEvent
    object SaveShot : AddShotUiEvent
    object BackClicked : AddShotUiEvent
}

@HiltViewModel
class AddShotViewModel private constructor(
    private val repository: ShotRepository,
    private val nutritionRepository: NutritionRepository?,
    private val clock: Clock
) : ViewModel() {

    @Inject
    constructor(
        repository: ShotRepository,
        nutritionRepository: NutritionRepository
    ) : this(
        repository = repository,
        nutritionRepository = nutritionRepository as NutritionRepository?,
        clock = Clock.systemDefaultZone()
    )

    constructor(repository: ShotRepository) : this(
        repository = repository,
        nutritionRepository = null,
        clock = Clock.systemDefaultZone()
    )

    private val _uiState = MutableStateFlow(AddShotUiState())
    val uiState: StateFlow<AddShotUiState> = _uiState.asStateFlow()

    fun onEvent(event: AddShotUiEvent) {
        when (event) {
            is AddShotUiEvent.MgChanged -> _uiState.update { it.copy(mg = event.value) }
            AddShotUiEvent.SaveShot -> saveShot()
            AddShotUiEvent.BackClicked -> { /* Handled in Route */ }
        }
    }

    fun quickLogShot(
        mgValue: Int,
        sourceName: String = "Wear Quick Shot",
        onComplete: () -> Unit = {}
    ) {
        if (mgValue <= 0) return
        _uiState.update { it.copy(mg = mgValue.toString(), isSaving = true) }
        val now = clock.instant()
        val shot = CaffeineShot(
            id = UUID.randomUUID().toString(),
            mg = mgValue,
            timestamp = now.toEpochMilli(),
            sourceName = sourceName,
            isPlanned = false
        )
        viewModelScope.launch {
            withContext(NonCancellable) {
                repository.addShot(shot)
                nutritionRepository?.addCaffeineRecord(
                    amountMg = mgValue.toDouble(),
                    sourceName = sourceName,
                    timestamp = now
                )
            }
            _uiState.update { it.copy(isSaving = false, isSuccess = true) }
            onComplete()
        }
    }

    private fun saveShot() {
        val mgValue = _uiState.value.mg.toIntOrNull() ?: return
        if (mgValue <= 0) return
        quickLogShot(mgValue = mgValue)
    }
}
