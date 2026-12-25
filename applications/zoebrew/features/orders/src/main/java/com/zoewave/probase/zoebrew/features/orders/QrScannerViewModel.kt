package com.zoewave.probase.zoebrew.features.orders

import com.zoewave.probase.zoebrew.model.navigation.QrScanPurpose
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.zoewave.probase.zoebrew.model.ServiceMode

data class QrScannerUiState(
    val purpose: QrScanPurpose = QrScanPurpose.CAFE_TABLE_TOKEN,
    /** The order being collected, when confirming arrival. */
    val targetOrderId: String? = null,
    val error: String? = null,
    val isDone: Boolean = false,
    val isWorking: Boolean = false
)

sealed interface QrScannerEvent {
    data class ArrivalScanned(val orderId: String, val payload: String) : QrScannerEvent
    data class PickupCodeEntered(val orderId: String, val code: String) : QrScannerEvent
    data class TableCodeSubmitted(val code: String) : QrScannerEvent
    data class ScanFailed(val message: String) : QrScannerEvent
}

@HiltViewModel
class QrScannerViewModel @Inject constructor(
    private val ordering: ZoeBrewOrderingRepository,
    private val catalog: ZoeBrewCatalogSyncRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(QrScannerUiState())
    val uiState: StateFlow<QrScannerUiState> = _uiState.asStateFlow()

    private fun showError(message: String) { _uiState.value = QrScannerUiState(error = message) }

    private fun confirmArrival(orderId: String, code: String) = run {
        ordering.confirmArrival(orderId, code).exceptionOrNull()?.message
    }

    private fun submitTableToken(payload: String) = run {
        val token = payload.trim().uppercase()
        val location = catalog.locationsFlow.first().firstOrNull { !it.isPlaceholder && token in it.validTableTokens }
        if (location == null) {
            "That isn't a ZoeBrew table code."
        } else {
            ordering.selectLocationAndMode(location, ServiceMode.CAFE_TABLE_DELIVERY, token)
            null
        }
    }

    /** Runs [action], which returns an error message or null on success. */
    private fun run(action: suspend () -> String?) {
        if (_uiState.value.isWorking) return
        _uiState.value = QrScannerUiState(isWorking = true)
        viewModelScope.launch {
            val error = action()
            _uiState.value = QrScannerUiState(error = error, isDone = error == null)
        }
    }

    fun onEvent(event: QrScannerEvent) {
        when (event) {
            is QrScannerEvent.ArrivalScanned -> confirmArrival(event.orderId, event.payload)
            is QrScannerEvent.PickupCodeEntered -> confirmArrival(event.orderId, event.code)
            is QrScannerEvent.TableCodeSubmitted -> submitTableToken(event.code)
            is QrScannerEvent.ScanFailed -> showError(event.message)
        }
    }
}
