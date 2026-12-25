package com.zoewave.probase.zoebrew.features.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.zoewave.probase.zoebrew.model.SupportCase
import com.zoewave.probase.zoebrew.model.SupportIssueType

data class SupportUiState(
    /** Set when help was opened from an order. */
    val orderNumber: String? = null,
    val cases: List<SupportCase> = emptyList(),
    val savedCaseId: String? = null
)

sealed interface SupportEvent {
    data class Submit(val orderNumber: String?, val issueType: SupportIssueType, val notes: String) : SupportEvent
}

@HiltViewModel
class SupportViewModel @Inject constructor(
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {
    private val savedCaseId = MutableStateFlow<String?>(null)

    val uiState = combine(ordering.supportCasesFlow, savedCaseId) { cases, savedId ->
        SupportUiState(cases = cases, savedCaseId = savedId)
    }.stateIn(viewModelScope, SharingStarted.Lazily, SupportUiState())

    private fun submit(orderNumber: String?, issueType: SupportIssueType, notes: String) {
        viewModelScope.launch {
            savedCaseId.value = ordering.createSupportCase(orderNumber, issueType, notes.trim()).caseId
        }
    }

    fun onEvent(event: SupportEvent) {
        when (event) {
            is SupportEvent.Submit -> submit(event.orderNumber, event.issueType, event.notes)
        }
    }
}
