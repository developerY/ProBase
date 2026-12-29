package com.zoewave.probase.seaweed.mobile.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.seaweed.data.BudgetTargetRepository
import com.zoewave.probase.seaweed.data.CategoryRepository
import com.zoewave.probase.seaweed.data.FinancialRepository
import com.zoewave.probase.seaweed.data.SeaweedDataManagementService
import com.zoewave.probase.seaweed.data.TransactionRepository
import com.zoewave.probase.seaweed.model.BudgetTarget
import com.zoewave.probase.seaweed.model.Category
import com.zoewave.probase.seaweed.model.SpendingType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetTargetRepository,
    private val financialRepository: FinancialRepository,
    private val dataManagementService: SeaweedDataManagementService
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
                    val tx = repository.getTransaction(event.id).firstOrNull()
                    repository.deleteTransaction(event.id)
                    tx?.receiptUri?.takeIf { it.startsWith("doc_") }?.let { docId ->
                        dataManagementService.deleteEvidenceFilesForDocument(docId)
                    }
                }
                is HomeUiEvent.DeleteCategory -> {
                    val matchingTxs = repository.getAllTransactions().firstOrNull()
                        ?.filter { it.categoryId == event.categoryId }
                        .orEmpty()
                    repository.deleteTransactionsByCategory(event.categoryId)
                    matchingTxs.mapNotNull { it.receiptUri }.filter { it.startsWith("doc_") }.forEach { docId ->
                        dataManagementService.deleteEvidenceFilesForDocument(docId)
                    }
                    budgetRepository.deleteBudget(event.categoryId)
                    categoryRepository.deleteCategory(event.categoryId)
                }
                is HomeUiEvent.CombineCategories -> {
                    repository.updateTransactionsCategory(event.fromId, event.toId)
                    val fromBudget = budgetRepository.getBudget(event.fromId).firstOrNull()
                    val toBudget = budgetRepository.getBudget(event.toId).firstOrNull()
                    if (fromBudget != null) {
                        val newLimit = (toBudget?.limitAmountCents ?: 0L) + fromBudget.limitAmountCents
                        budgetRepository.saveBudget(BudgetTarget(event.toId, newLimit))
                    }
                    budgetRepository.deleteBudget(event.fromId)
                    categoryRepository.deleteCategory(event.fromId)
                }
                is HomeUiEvent.AddCategory -> {
                    val id = UUID.randomUUID().toString()
                    categoryRepository.saveCategory(
                        Category(id = id, name = event.name, defaultType = SpendingType.WANT, icon = "📦")
                    )
                }
                HomeUiEvent.OnBackClicked -> { /* Handled in Route */ }
            }
        }
    }
}
