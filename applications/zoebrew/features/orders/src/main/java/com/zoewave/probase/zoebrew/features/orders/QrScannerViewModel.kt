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

    private fun confirmArrivalByScan(orderId: String, payload: String) = run {
        // TODO(section 3): check the payload against the store once arrival codes are defined.
        ordering.confirmArrivalViaQr(orderId, payload)
        null
    }

    private fun confirmArrivalByCode(orderId: String, code: String) = run {
        val order = ordering.ordersFlow.first().firstOrNull { it.orderId == orderId }
        if (order == null || order.pickupCode != code.trim()) {
            "That isn't the pickup code for this order."
        } else {
            ordering.confirmArrivalViaQr(orderId, code.trim())
            null
        }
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
            is QrScannerEvent.ArrivalScanned -> confirmArrivalByScan(event.orderId, event.payload)
            is QrScannerEvent.PickupCodeEntered -> confirmArrivalByCode(event.orderId, event.code)
            is QrScannerEvent.TableCodeSubmitted -> submitTableToken(event.code)
            is QrScannerEvent.ScanFailed -> showError(event.message)
        }
    }
}
