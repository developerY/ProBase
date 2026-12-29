package com.zoewave.probase.seaweed.wear.features.home

import com.zoewave.probase.seaweed.model.Category
import com.zoewave.probase.seaweed.model.FinancialProfile
import com.zoewave.probase.seaweed.model.Transaction

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(
        val profile: FinancialProfile,
        val recentTransactions: List<Transaction>,
        val categories: List<Category> = emptyList(),
        val selectedCategory: Category? = null,
        val categoryNamesById: Map<String, String> = emptyMap()
    ) : HomeUiState
}

sealed interface HomeUiEvent {
    data object CycleQuickCategory : HomeUiEvent
    data class LogQuickExpense(val positiveAmountCents: Long) : HomeUiEvent
    data class AdjustMonthlyIncome(val deltaDollars: Double) : HomeUiEvent
    data object NavigateToTransactions : HomeUiEvent
    data object NavigateToBills : HomeUiEvent
}
