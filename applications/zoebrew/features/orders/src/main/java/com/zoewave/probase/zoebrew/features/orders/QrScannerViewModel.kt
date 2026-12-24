package com.zoewave.probase.zoebrew.features.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class QrScannerViewModel @Inject constructor(
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    fun confirmArrival(orderId: String, payload: String) {
        viewModelScope.launch {
            ordering.confirmArrivalViaQr(orderId, payload)
            _status.value = "Arrival Confirmed"
        }
    }
}
