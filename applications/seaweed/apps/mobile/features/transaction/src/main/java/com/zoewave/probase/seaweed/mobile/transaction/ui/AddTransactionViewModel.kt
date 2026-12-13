package com.zoewave.probase.seaweed.mobile.transaction.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.core.data.repository.travel.LocationRepository
import com.zoewave.probase.core.util.CurrencyUtils
import com.zoewave.probase.features.ai.capture.data.ImageLoader
import com.zoewave.probase.core.data.repository.AiConfigurationSettings
import com.zoewave.probase.features.ai.vision.receipt.ReceiptOrchestrator
import com.zoewave.probase.seaweed.data.BudgetTargetRepository
import com.zoewave.probase.seaweed.data.CategoryRepository
import com.zoewave.probase.seaweed.data.TransactionRepository
import com.zoewave.probase.seaweed.features.cashflow.domain.CashFlowRepository
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.InterventionAction
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.InterventionFlowOrchestrator
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.InterventionState
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.TransactionStatus
import com.zoewave.probase.seaweed.mobile.transaction.R
import com.zoewave.probase.seaweed.model.SpendingType
import com.zoewave.probase.seaweed.model.Transaction
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import com.zoewave.probase.seaweed.model.finance.common.PipelineGear
import com.zoewave.probase.seaweed.model.finance.common.PipelineGearLogger
import com.zoewave.probase.seaweed.model.finance.StrictMoneyParser
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class AddTransactionUiState(
    val amount: String = "",
    val category: String = "",
    val description: String = "",
    val importance: SpendingType = SpendingType.NEED,
    val receiptUri: String? = null,
    val isSuccess: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isTipWidgetVisible: Boolean = false,
    val tipPercentage: Int? = null,
    val customTipAmount: String = "",
    val isSplitWidgetVisible: Boolean = false,
    val splitCount: Int = 1,
    val recentCategories: List<String> = emptyList(),
    val isCategorySuggestionsVisible: Boolean = false,
    val showCaptureTypeSelection: Boolean = false,
    val userContextComment: String = "",
    val lastAiDebugInfo: AiDebugInfo? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isCapturingLocation: Boolean = false,
    val transactionDate: Long? = null,
    val interventionState: InterventionState? = null
)

@Serializable
data class AiDebugInfo(
    val rawResponse: String,
    val logs: List<String>,
    val engineUsed: String,
    val whatIsThis: String? = null
)

sealed interface AddTransactionUiEvent {
    data class AmountChanged(val value: String) : AddTransactionUiEvent
    data class CategoryChanged(val value: String) : AddTransactionUiEvent
    data class ImportanceChanged(val value: SpendingType) : AddTransactionUiEvent
    data class DescriptionChanged(val value: String) : AddTransactionUiEvent
    data class ReceiptAttached(val uri: String) : AddTransactionUiEvent
    object ClearTransactionDate : AddTransactionUiEvent
    object SaveTransaction : AddTransactionUiEvent
    object BackClicked : AddTransactionUiEvent
    object SuccessConsumed : AddTransactionUiEvent
    object ToggleTipWidget : AddTransactionUiEvent
    data class SelectTipPercentage(val percentage: Int?) : AddTransactionUiEvent
    data class CustomTipAmountChanged(val value: String) : AddTransactionUiEvent
    object ToggleSplitWidget : AddTransactionUiEvent
    data class SplitCountChanged(val count: Int) : AddTransactionUiEvent
    data class SetCategorySuggestionsVisible(val visible: Boolean) : AddTransactionUiEvent
    data class AdjustAmount(val delta: Double) : AddTransactionUiEvent
    data class ReceiptImageCaptured(val bitmap: Bitmap) : AddTransactionUiEvent
    object SelectReceiptMode : AddTransactionUiEvent
    data class SelectPurchaseMode(val comment: String) : AddTransactionUiEvent
    data class UserCommentChanged(val comment: String) : AddTransactionUiEvent
    object CancelCaptureSelection : AddTransactionUiEvent
    object DebugAiClicked : AddTransactionUiEvent
    object CaptureLocation : AddTransactionUiEvent
    data class ResolveIntervention(val action: InterventionAction) : AddTransactionUiEvent
}

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val budgetRepository: BudgetTargetRepository,
    private val categoryRepository: CategoryRepository,
    private val locationRepository: LocationRepository,
    private val imageLoader: ImageLoader,
    private val orchestrator: ReceiptOrchestrator,
    private val documentPipelineOrchestrator: com.zoewave.probase.seaweed.data.finance.pipeline.DocumentPipelineOrchestrator,
    val spendingControlOrchestrator: InterventionFlowOrchestrator,
    private val cashFlowRepository: CashFlowRepository,
    @ApplicationContext private val context: Context,
    private val aiSettings: AiConfigurationSettings
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddTransactionUiState())
    
    val uiState: StateFlow<AddTransactionUiState> = combine(
        _uiState,
        repository.getAllTransactions(),
        budgetRepository.getAllBudgets(),
        spendingControlOrchestrator.interventionState
    ) { state, transactions, budgets, intervention ->
        val transactionCategories = transactions.map { it.categoryId }.distinct()
        val budgetCategories = budgets.map { it.categoryId }
        val allCategories = (transactionCategories + budgetCategories).distinct().sorted()
        state.copy(
            recentCategories = allCategories,
            interventionState = intervention
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AddTransactionUiState()
    )

    fun onEvent(event: AddTransactionUiEvent) {
        when (event) {
            is AddTransactionUiEvent.AmountChanged -> _uiState.update { it.copy(amount = event.value, errorMessage = null) }
            is AddTransactionUiEvent.CategoryChanged -> _uiState.update { it.copy(category = event.value, errorMessage = null) }
            is AddTransactionUiEvent.ImportanceChanged -> _uiState.update { it.copy(importance = event.value) }
            is AddTransactionUiEvent.DescriptionChanged -> _uiState.update { it.copy(description = event.value, errorMessage = null) }
            is AddTransactionUiEvent.ReceiptAttached -> {
                _uiState.update { it.copy(receiptUri = event.uri, showCaptureTypeSelection = true, errorMessage = null) }
            }
            AddTransactionUiEvent.ClearTransactionDate -> {
                _uiState.update { it.copy(transactionDate = null) }
            }
            AddTransactionUiEvent.SelectReceiptMode -> {
                val uri = _uiState.value.receiptUri
                _uiState.update { it.copy(showCaptureTypeSelection = false) }
                if (uri != null) processReceiptUri(uri, null)
            }
            is AddTransactionUiEvent.SelectPurchaseMode -> {
                val uri = _uiState.value.receiptUri
                _uiState.update { it.copy(showCaptureTypeSelection = false) }
                if (uri != null) processReceiptUri(uri, event.comment)
            }
            is AddTransactionUiEvent.UserCommentChanged -> {
                _uiState.update { it.copy(userContextComment = event.comment) }
            }
            AddTransactionUiEvent.CancelCaptureSelection -> {
                _uiState.update { it.copy(showCaptureTypeSelection = false, receiptUri = null) }
            }
            AddTransactionUiEvent.CaptureLocation -> {
                viewModelScope.launch {
                    _uiState.update { it.copy(isCapturingLocation = true) }
                    locationRepository.updateLocation()
                    val location = locationRepository.currentLocation.firstOrNull()
                    _uiState.update { it.copy(
                        latitude = location?.latitude,
                        longitude = location?.longitude,
                        isCapturingLocation = false
                    ) }
                }
            }
            AddTransactionUiEvent.DebugAiClicked -> { /* Handled in Route */ }
            is AddTransactionUiEvent.ResolveIntervention -> {
                viewModelScope.launch {
                    spendingControlOrchestrator.resolveIntervention(event.action)
                    if (event.action == InterventionAction.Override) {
                        saveTransaction()
                    }
                }
            }
            AddTransactionUiEvent.SaveTransaction -> saveTransaction()
            AddTransactionUiEvent.BackClicked -> { /* Handled in Route */ }
            AddTransactionUiEvent.SuccessConsumed -> _uiState.update { it.copy(isSuccess = false) }
            AddTransactionUiEvent.ToggleTipWidget -> _uiState.update { it.copy(isTipWidgetVisible = !it.isTipWidgetVisible) }
            is AddTransactionUiEvent.SelectTipPercentage -> {
                _uiState.update { state ->
                    val baseAmount = state.amount.toDoubleOrNull() ?: 0.0
                    val tipAmount = if (event.percentage != null) {
                        baseAmount * (event.percentage / 100.0)
                    } else {
                        0.0
                    }
                    state.copy(
                        tipPercentage = event.percentage,
                        customTipAmount = if (event.percentage != null) String.format(Locale.getDefault(), "%.2f", tipAmount) else ""
                    )
                }
            }
            is AddTransactionUiEvent.CustomTipAmountChanged -> {
                _uiState.update { it.copy(customTipAmount = event.value, tipPercentage = null) }
            }
            AddTransactionUiEvent.ToggleSplitWidget -> _uiState.update { it.copy(isSplitWidgetVisible = !it.isSplitWidgetVisible) }
            is AddTransactionUiEvent.SplitCountChanged -> _uiState.update { it.copy(splitCount = event.count.coerceAtLeast(1)) }
            is AddTransactionUiEvent.SetCategorySuggestionsVisible -> _uiState.update { it.copy(isCategorySuggestionsVisible = event.visible) }
            is AddTransactionUiEvent.AdjustAmount -> {
                _uiState.update { state ->
                    val currentAmount = state.amount.toDoubleOrNull() ?: 0.0
                    val newAmount = (currentAmount + event.delta).coerceAtLeast(0.0)
                    state.copy(amount = if (newAmount > 0) String.format(Locale.getDefault(), "%.2f", newAmount) else "")
                }
            }
            is AddTransactionUiEvent.ReceiptImageCaptured -> processReceiptImage(event.bitmap)
        }
    }

    private fun processReceiptImage(bitmap: Bitmap, userComment: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // Call the REAL Pipeline Orchestrator to execute the 8-Gears!
                val output = documentPipelineOrchestrator.processCapturedBitmap(
                    rawBitmapInput = bitmap
                )
                
                val interpretation = output.finalInterpretation
                val primaryExpense = interpretation.financialEvents.firstOrNull { it.eventKind.name == "PURCHASE_EXPENSE" }
                val amount = primaryExpense?.amount?.amountMinor?.let { it / 100.0 } ?: 0.0
                
                _uiState.update { 
                    it.copy(
                        amount = if (amount > 0) String.format(Locale.getDefault(), "%.2f", amount) else it.amount,
                        category = primaryExpense?.categoryId ?: it.category,
                        description = primaryExpense?.description ?: interpretation.merchantOrIssuer?.value ?: it.description,
                        transactionDate = null, // Using Long timestamp in this UI currently
                        isLoading = false,
                        errorMessage = null,
                        lastAiDebugInfo = AiDebugInfo(
                            rawResponse = "Resolved via ${output.providerUsed}",
                            logs = listOf("Executed 8-Gear Deterministic Pipeline"),
                            engineUsed = output.providerUsed,
                            whatIsThis = "Processed Receipt"
                        )
                    )
                }
                

            } catch (e: Exception) {
                
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to parse receipt: ${e.message}") }
            }
        }
    }

    private fun processReceiptUri(uri: String, userComment: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val bitmap = imageLoader.loadBitmap(uri)
            if (bitmap != null) {
                processReceiptImage(bitmap, userComment)
            } else {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to load image for AI analysis") }
            }
        }
    }

    private fun saveTransaction() {
        val amountValue = _uiState.value.amount.toDoubleOrNull() ?: 0.0
        val tipValue = _uiState.value.customTipAmount.toDoubleOrNull() ?: 0.0
        val totalAmount = amountValue + tipValue

        if (totalAmount <= 0.0 || _uiState.value.category.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid amount and category") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            // --- Real-Time Awareness Impact ---
            val cashFlowSummary = cashFlowRepository.getCurrentMonthSummary().firstOrNull()
            val impactMessage = cashFlowSummary?.let { summary ->
                val amountCents = CurrencyUtils.toCents(totalAmount)
                val newNet = summary.netBalanceCents - amountCents
                val paceImpact = context.getString(
                    R.string.applications_seaweed_apps_mobile_features_transaction_impact_pace, 
                    30 - java.time.LocalDate.now().dayOfMonth
                )
                val netImpact = if (newNet < 0) {
                    context.getString(
                        R.string.applications_seaweed_apps_mobile_features_transaction_impact_deficit, 
                        CurrencyUtils.formatCents(-newNet)
                    )
                } else {
                    context.getString(
                        R.string.applications_seaweed_apps_mobile_features_transaction_impact_savings, 
                        CurrencyUtils.formatCents(amountCents)
                    )
                }
                "$paceImpact\n\n$netImpact"
            }

            // --- Spending Control Intervention Step ---
            val authStatus = spendingControlOrchestrator.interceptTransaction(
                merchantName = _uiState.value.description.ifBlank { "New Purchase" },
                amountCents = CurrencyUtils.toCents(totalAmount),
                impactMessage = impactMessage
            )

            if (authStatus is TransactionStatus.Declined) {
                PipelineGearLogger.d(PipelineGear.GEAR_8_DB_ENVELOPE, "GLOBAL") {
                    "Category '${_uiState.value.category}' maps to Envelope (spent > limit). Triggering InterventionDialog!"
                }
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            // ------------------------------------------

            PipelineGearLogger.d(PipelineGear.GEAR_8_DB_ENVELOPE, "GLOBAL") {
                "Saved plain transaction locally"

            }

            val transaction = Transaction(
                id = UUID.randomUUID().toString(),
                amountCents = CurrencyUtils.toCents(totalAmount),
                categoryId = resolveCategoryId(_uiState.value.category), // Assuming category is the ID here for now
                description = _uiState.value.description,
                timestamp = _uiState.value.transactionDate ?: System.currentTimeMillis(),
                receiptUri = _uiState.value.receiptUri,
                defaultType = _uiState.value.importance,
                latitude = _uiState.value.latitude,
                longitude = _uiState.value.longitude
            )
            try {
                repository.addTransaction(transaction)
                _uiState.update { it.copy(isSuccess = true, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message ) }
            }
        }
    }

    private suspend fun resolveCategoryId(categoryNameOrId: String): String {
        val input = categoryNameOrId.trim()
        
        val byId = categoryRepository.getCategoryById(input)
        if (byId != null) return byId.id
        
        val byName = categoryRepository.getCategoryByName(input)
        if (byName != null) return byName.id
        
        val lowerInput = input.lowercase()
        val mappedId = when {
            lowerInput in listOf("uncategorized", "general", "general_id", "other", "misc", "misc_id") -> "general_id"
            lowerInput in listOf("coffee", "dining", "restaurant", "food") -> "food_id"
            else -> null
        }
        
        if (mappedId != null) {
            val mappedExisting = categoryRepository.getCategoryById(mappedId)
            if (mappedExisting != null) return mappedExisting.id
        }

        if (input.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) || input.endsWith("_id")) {
            return "general_id"
        }

        val generatedId = java.util.UUID.randomUUID().toString()
        categoryRepository.saveCategory(com.zoewave.probase.seaweed.model.Category(id = generatedId, name = input, defaultType = com.zoewave.probase.seaweed.model.SpendingType.WANT, icon = "🏷️"))
        return generatedId
    }
}

