package com.zoewave.probase.ashbike.wear.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: AppSettingsRepository
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> =
        combine(repository.autoPauseEnabledFlow, repository.unitsFlow) { autoPause, units ->
            SettingsUiState(
                isAutoPauseEnabled = autoPause,
                isMetricUnits = UnitSystem.fromSetting(units) == UnitSystem.METRIC
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SettingsUiState()
        )

    fun onEvent(event: SettingsEvent) {
        viewModelScope.launch {
            when (event) {
                is SettingsEvent.ToggleAutoPause -> repository.setAutoPauseEnabled(event.isEnabled)
                is SettingsEvent.ToggleMetricUnits ->
                    repository.setUnits(if (event.isMetric) "Metric (SI)" else "Imperial")
            }
        }
    }
}
