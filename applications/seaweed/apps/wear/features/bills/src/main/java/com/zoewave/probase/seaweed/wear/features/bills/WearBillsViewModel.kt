package com.zoewave.probase.seaweed.wear.features.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.seaweed.data.CategoryRepository
import com.zoewave.probase.seaweed.data.FinancialRepository
import com.zoewave.probase.seaweed.data.RecurringExpenseRepository
import com.zoewave.probase.seaweed.model.RecurringExpense
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class WearBillsViewModel @Inject constructor(
    private val repository: RecurringExpenseRepository,
    private val financialRepository: FinancialRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    val uiState: StateFlow<WearBillsUiState> = combine(
        financialRepository.getFinancialProfile(),
        repository.getAllExpenses(),
        categoryRepository.getAllCategories()
    ) { profile, expenses, categories ->
        val filteredExpenses = expenses
            .filter { it.averageAmountCents > 0L }
            .sortedByDescending { it.averageAmountCents }
        WearBillsUiState.Success(
            expenses = filteredExpenses,
            totalMonthlyFixedCostsCents = profile.totalFixedCostsCents,
            categoryNamesById = categories.associate { it.id to it.name }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WearBillsUiState.Loading
    )

    fun onEvent(event: WearBillsUiEvent) {
        when (event) {
            WearBillsUiEvent.NavigateBack -> { /* Handled in Route */ }
        }
    }
}

sealed interface WearBillsUiState {
    data object Loading : WearBillsUiState
    data class Success(
        val expenses: List<RecurringExpense> = emptyList(),
        val totalMonthlyFixedCostsCents: Long = 0L,
        val categoryNamesById: Map<String, String> = emptyMap()
    ) : WearBillsUiState
}

sealed interface WearBillsUiEvent {
    data object NavigateBack : WearBillsUiEvent
}
