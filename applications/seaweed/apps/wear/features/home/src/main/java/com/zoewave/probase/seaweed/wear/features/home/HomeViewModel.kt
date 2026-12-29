package com.zoewave.probase.seaweed.wear.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.seaweed.data.CategoryRepository
import com.zoewave.probase.seaweed.data.FinancialRepository
import com.zoewave.probase.seaweed.data.TransactionRepository
import com.zoewave.probase.seaweed.data.UserSettingsRepository
import com.zoewave.probase.seaweed.model.Category
import com.zoewave.probase.seaweed.model.SpendingType
import com.zoewave.probase.seaweed.model.Transaction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val financialRepository: FinancialRepository,
    private val categoryRepository: CategoryRepository,
    private val userSettingsRepository: UserSettingsRepository,
    private val clock: Clock
) : ViewModel() {

    private val _selectedCategoryIndex = MutableStateFlow(0)

    val uiState: StateFlow<HomeUiState> = combine(
        financialRepository.getFinancialProfile(),
        transactionRepository.getAllTransactions(),
        categoryRepository.getAllCategories(),
        _selectedCategoryIndex
    ) { profile, transactions, categories, index ->
        val sortedCategories = categories.sortedBy { it.name }
        val activeCategory = if (sortedCategories.isNotEmpty()) {
            sortedCategories[index.mod(sortedCategories.size)]
        } else {
            null
        }
        HomeUiState.Success(
            profile = profile,
            recentTransactions = transactions.sortedByDescending { it.timestamp }.take(5),
            categories = sortedCategories,
            selectedCategory = activeCategory,
            categoryNamesById = categories.associate { it.id to it.name }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState.Loading
    )

    fun onEvent(event: HomeUiEvent) {
        when (event) {
            HomeUiEvent.CycleQuickCategory -> {
                _selectedCategoryIndex.value += 1
            }
            is HomeUiEvent.LogQuickExpense -> {
                val cents = abs(event.positiveAmountCents)
                if (cents <= 0L) return
                viewModelScope.launch {
                    val state = uiState.value as? HomeUiState.Success
                    val category = state?.selectedCategory
                        ?: Category("dining", "Dining", SpendingType.WANT, "🍽️")
                    transactionRepository.addTransaction(
                        Transaction(
                            id = UUID.randomUUID().toString(),
                            amountCents = -cents,
                            categoryId = category.id,
                            description = category.name,
                            timestamp = clock.millis(),
                            defaultType = category.defaultType
                        )
                    )
                }
            }
            is HomeUiEvent.AdjustMonthlyIncome -> {
                viewModelScope.launch {
                    val current = userSettingsRepository.getUserSettings().first()
                    val updatedIncome = (current.monthlyIncome + event.deltaDollars).coerceAtLeast(0.0)
                    userSettingsRepository.saveUserSettings(current.copy(monthlyIncome = updatedIncome))
                }
            }
            HomeUiEvent.NavigateToTransactions -> { /* Handled in Route */ }
            HomeUiEvent.NavigateToBills -> { /* Handled in Route */ }
        }
    }
}
