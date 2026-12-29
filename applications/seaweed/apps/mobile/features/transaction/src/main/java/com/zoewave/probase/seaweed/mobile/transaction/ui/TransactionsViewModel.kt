package com.zoewave.probase.seaweed.mobile.transaction.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.seaweed.data.CategoryRepository
import com.zoewave.probase.seaweed.data.SeaweedDataManagementService
import com.zoewave.probase.seaweed.data.TransactionRepository
import com.zoewave.probase.seaweed.model.Category
import com.zoewave.probase.seaweed.model.Transaction
import com.zoewave.probase.seaweed.model.navigation.TransactionTab
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val dataManagementService: SeaweedDataManagementService
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _selectedTransactionId = MutableStateFlow<String?>(null)
    private val _selectedTab = MutableStateFlow(TransactionTab.RECENT)
    private var isCategoryInitialized = false
    private var isTabInitialized = false

    fun setInitialCategory(category: String?) {
        if (!isCategoryInitialized && category != null) {
            _selectedCategory.value = category
            isCategoryInitialized = true
        }
    }

    fun setInitialTab(tab: TransactionTab) {
        if (!isTabInitialized) {
            _selectedTab.value = tab
            isTabInitialized = true
        }
    }

    private val _selectedTransaction = _selectedTransactionId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.getTransaction(id)
    }

    val uiState: StateFlow<TransactionsUiState> = combine(
        repository.getAllTransactions(),
        categoryRepository.getAllCategories(),
        _selectedCategory,
        _selectedTransactionId,
        _selectedTransaction,
        _selectedTab
    ) { params: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val transactions = params[0] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val categoryModels = params[1] as List<Category>
        val selectedCategoryName = params[2] as String?
        val selectedTransactionId = params[3] as String?
        val selectedTransaction = params[4] as Transaction?
        val selectedTab = params[5] as TransactionTab

        val categories = categoryModels.map { it.name }.sorted()
        val catMap = categoryModels.associate { it.id to it.name }
        val filteredTransactions = if (selectedCategoryName == null) {
            transactions
        } else {
            val catId = categoryModels.find { it.name == selectedCategoryName }?.id
            transactions.filter { it.categoryId == catId }
        }
        TransactionsUiState.Success(
            transactions = transactions,
            filteredTransactions = filteredTransactions,
            categories = categories,
            categoryMap = catMap,
            selectedCategory = selectedCategoryName,
            selectedTransactionId = selectedTransactionId,
            selectedTransaction = selectedTransaction,
            selectedTab = selectedTab
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState.Loading
    )

    fun onEvent(event: TransactionsUiEvent) {
        when (event) {
            is TransactionsUiEvent.DeleteTransaction -> {
                viewModelScope.launch {
                    val tx = repository.getTransaction(event.id).firstOrNull()
                    repository.deleteTransaction(event.id)
                    tx?.receiptUri?.let { uri ->
                        dataManagementService.deleteEvidenceFilesForDocument(uri)
                    }
                }
            }
            is TransactionsUiEvent.SelectCategory -> {
                _selectedCategory.value = event.category
            }
            is TransactionsUiEvent.SelectTransaction -> {
                _selectedTransactionId.value = event.id
            }
            is TransactionsUiEvent.SelectTab -> {
                _selectedTab.value = event.tab
            }
            is TransactionsUiEvent.UpdateImportance -> {
                viewModelScope.launch {
                    val transaction = (uiState.value as? TransactionsUiState.Success)?.transactions?.find { it.id == event.id }
                    transaction?.let {
                        repository.addTransaction(it.copy(userOverrideType = event.importance))
                    }
                }
            }
            is TransactionsUiEvent.NavigateTo -> { /* Handled in Route */ }
            TransactionsUiEvent.OnBack -> { /* Handled in Route */ }
        }
    }
}
