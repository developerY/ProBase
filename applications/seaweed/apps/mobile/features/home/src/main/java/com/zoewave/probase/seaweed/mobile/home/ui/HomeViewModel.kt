package com.zoewave.probase.seaweed.mobile.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.seaweed.data.BudgetTargetRepository
import com.zoewave.probase.seaweed.data.CategoryRepository
import com.zoewave.probase.seaweed.data.FinancialRepository
import com.zoewave.probase.seaweed.data.TestDataGenerator
import com.zoewave.probase.seaweed.data.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetTargetRepository,
    private val financialRepository: FinancialRepository,
    private val testDataGenerator: TestDataGenerator
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        financialRepository.getFinancialProfile(),
        repository.getAllTransactions()
    ) { profile, transactions ->
        HomeUiState.Success(
            profile = profile,
            transactions = transactions.sortedByDescending { it.timestamp }.take(10)
        )
    }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState.Loading
        )

    fun onEvent(event: HomeUiEvent) {
        viewModelScope.launch {
            when (event) {
                is HomeUiEvent.DeleteTransaction -> {
                    repository.deleteTransaction(event.id)
                }
                is HomeUiEvent.DeleteCategory -> {
                    repository.deleteTransactionsByCategory(event.categoryId)
                    budgetRepository.deleteBudget(event.categoryId)
                    categoryRepository.deleteCategory(event.categoryId)
                }
                is HomeUiEvent.CombineCategories -> {
                    repository.updateTransactionsCategory(event.fromId, event.toId)
                    val fromBudget = budgetRepository.getBudget(event.fromId).firstOrNull()
                    val toBudget = budgetRepository.getBudget(event.toId).firstOrNull()
                    if (fromBudget != null) {
                        val newLimit = (toBudget?.limitAmountCents ?: 0L) + fromBudget.limitAmountCents
                        budgetRepository.saveBudget(com.zoewave.probase.seaweed.model.BudgetTarget(event.toId, newLimit))
                    }
                    budgetRepository.deleteBudget(event.fromId)
                    categoryRepository.deleteCategory(event.fromId)
                }
                is HomeUiEvent.AddCategory -> { 
                    val id = java.util.UUID.randomUUID().toString()
                    categoryRepository.saveCategory(com.zoewave.probase.seaweed.model.Category(id = id, name = event.name, defaultType = com.zoewave.probase.seaweed.model.SpendingType.WANT, icon = "📦"))
                }

                HomeUiEvent.OnBackClicked -> { /* Handled in Route */ }
            }
        }
    }
}
