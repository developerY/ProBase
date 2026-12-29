package com.zoewave.probase.seaweed.mobile.transaction.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.core.util.CurrencyUtils
import com.zoewave.probase.features.ai.capture.data.ImageLoader
import com.zoewave.probase.seaweed.data.BudgetTargetRepository
import com.zoewave.probase.seaweed.data.CategoryRepository
import com.zoewave.probase.seaweed.data.SeaweedDataManagementService
import com.zoewave.probase.seaweed.data.TransactionRepository
import com.zoewave.probase.seaweed.data.finance.pipeline.DocumentPipelineOrchestrator
import com.zoewave.probase.seaweed.features.cashflow.domain.CashFlowRepository
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.InterventionAction
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.InterventionFlowOrchestrator
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.InterventionState
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.TransactionStatus
import com.zoewave.probase.seaweed.mobile.transaction.R
import com.zoewave.probase.seaweed.model.Category
import com.zoewave.probase.seaweed.model.SpendingType
import com.zoewave.probase.seaweed.model.Transaction
import com.zoewave.probase.seaweed.model.finance.SeaweedMoney
import com.zoewave.probase.seaweed.model.finance.common.PipelineGear
import com.zoewave.probase.seaweed.model.finance.common.PipelineGearLogger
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
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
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
    data class ResolveIntervention(val action: InterventionAction) : AddTransactionUiEvent
}

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val budgetRepository: BudgetTargetRepository,
    private val categoryRepository: CategoryRepository,
    private val imageLoader: ImageLoader,
    private val documentPipelineOrchestrator: DocumentPipelineOrchestrator,
    val spendingControlOrchestrator: InterventionFlowOrchestrator,
    private val cashFlowRepository: CashFlowRepository,
    private val dataManagementService: SeaweedDataManagementService,
    private val clock: Clock,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddTransactionUiState())
    private var pendingScannedDocumentId: String? = null

    val uiState: StateFlow<AddTransactionUiState> = combine(
        _uiState,
        repository.getAllTransactions(),
        budgetRepository.getAllBudgets(),
        categoryRepository.getAllCategories(),
        spendingControlOrchestrator.interventionState
    ) { state, transactions, budgets, categories, intervention ->
        val categoryNameById = categories.associate { it.id to it.name }
        val activeIds = (transactions.map { it.categoryId } + budgets.map { it.categoryId }).distinct()
        val displayNames = activeIds
            .mapNotNull { id -> categoryNameById[id] }
            .distinct()
            .sorted()
        state.copy(
            recentCategories = displayNames,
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
                if (uri != null) processReceiptUri(uri, _uiState.value.userContextComment.takeIf { it.isNotBlank() })
            }
            is AddTransactionUiEvent.SelectPurchaseMode -> {
                val uri = _uiState.value.receiptUri
                _uiState.update { it.copy(showCaptureTypeSelection = false) }
                if (uri != null) processReceiptUri(uri, event.comment.takeIf { it.isNotBlank() })
            }
            is AddTransactionUiEvent.UserCommentChanged -> {
                _uiState.update { it.copy(userContextComment = event.comment) }
            }
            AddTransactionUiEvent.CancelCaptureSelection -> {
                val discardedDocId = pendingScannedDocumentId
                pendingScannedDocumentId = null
                _uiState.update { it.copy(showCaptureTypeSelection = false, receiptUri = null) }
                if (discardedDocId != null) {
                    viewModelScope.launch {
                        dataManagementService.deleteEvidenceFilesForDocument(discardedDocId)
                    }
                }
            }
            AddTransactionUiEvent.DebugAiClicked -> { /* Handled in Route */ }
            is AddTransactionUiEvent.ResolveIntervention -> {
                viewModelScope.launch {
                    spendingControlOrchestrator.resolveIntervention(event.action)
                    if (event.action == InterventionAction.Override) {
                        saveTransaction(bypassIntervention = true)
                    }
                }
            }
            AddTransactionUiEvent.SaveTransaction -> saveTransaction(bypassIntervention = false)
            AddTransactionUiEvent.BackClicked -> {
                val discardedDocId = pendingScannedDocumentId
                pendingScannedDocumentId = null
                if (discardedDocId != null) {
                    viewModelScope.launch {
                        dataManagementService.deleteEvidenceFilesForDocument(discardedDocId)
                    }
                }
            }
            AddTransactionUiEvent.SuccessConsumed -> _uiState.update { it.copy(isSuccess = false) }
            AddTransactionUiEvent.ToggleTipWidget -> _uiState.update { it.copy(isTipWidgetVisible = !it.isTipWidgetVisible) }
            is AddTransactionUiEvent.SelectTipPercentage -> {
                _uiState.update { state ->
                    val baseCents = SeaweedMoney.parseMajorToMinor(state.amount) ?: 0L
                    val tipString = if (event.percentage != null && baseCents > 0L) {
                        val tipCents = BigDecimal.valueOf(baseCents)
                            .multiply(BigDecimal.valueOf(event.percentage.toLong()))
                            .divide(BigDecimal.valueOf(100L), 0, RoundingMode.HALF_UP)
                            .longValueExact()
                        SeaweedMoney.minorToMajorString(tipCents)
                    } else {
                        ""
                    }
                    state.copy(
                        tipPercentage = event.percentage,
                        customTipAmount = tipString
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
                    val currentCents = SeaweedMoney.parseMajorToMinor(state.amount) ?: 0L
                    val deltaCents = SeaweedMoney.dollarsToCents(event.delta)
                    val newCents = (currentCents + deltaCents).coerceAtLeast(0L)
                    state.copy(
                        amount = if (newCents > 0L) SeaweedMoney.minorToMajorString(newCents) else "",
                        errorMessage = null
                    )
                }
            }
            is AddTransactionUiEvent.ReceiptImageCaptured -> processReceiptImage(event.bitmap, _uiState.value.userContextComment.takeIf { it.isNotBlank() })
        }
    }

    private fun processReceiptImage(bitmap: Bitmap, userComment: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                pendingScannedDocumentId?.let { staleId ->
                    dataManagementService.deleteEvidenceFilesForDocument(staleId)
                }

                val output = documentPipelineOrchestrator.processCapturedBitmap(
                    rawBitmapInput = bitmap
                )
                pendingScannedDocumentId = output.documentId

                val interpretation = output.finalInterpretation
                val primaryExpense = interpretation.financialEvents.firstOrNull {
                    it.eventKind.name == "PURCHASE_EXPENSE"
                } ?: interpretation.financialEvents.firstOrNull()

                val currencyAmount = primaryExpense?.amount ?: interpretation.documentTotal?.amount
                val formattedAmount = currencyAmount
                    ?.takeIf { kotlin.math.abs(it.amountMinor) > 0L }
                    ?.let { SeaweedMoney.minorToUnsignedMajorString(it.amountMinor, it.currencyScale) }

                val parsedEpochMs = interpretation.primaryDate?.isoDate?.let { iso ->
                    runCatching {
                        LocalDate.parse(iso).atStartOfDay(clock.zone).toInstant().toEpochMilli()
                    }.getOrNull()
                }

                val baseDescription = primaryExpense?.description
                    ?: interpretation.merchantOrIssuer?.value
                    ?: _uiState.value.description
                val mergedDescription = if (!userComment.isNullOrBlank() && baseDescription.isNotBlank()) {
                    "$baseDescription ($userComment)"
                } else {
                    userComment ?: baseDescription
                }

                val suggestedCategoryLabel = primaryExpense?.categoryId?.let { rawCat ->
                    resolveCategoryDisplayName(rawCat)
                }

                _uiState.update {
                    it.copy(
                        amount = formattedAmount ?: it.amount,
                        category = suggestedCategoryLabel ?: it.category,
                        description = mergedDescription,
                        transactionDate = parsedEpochMs ?: it.transactionDate,
                        isLoading = false,
                        errorMessage = null,
                        lastAiDebugInfo = AiDebugInfo(
                            rawResponse = "Resolved via ${output.providerUsed} (reviewRequired=${interpretation.reviewRequired})",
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
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val bitmap = imageLoader.loadBitmap(uri)
            if (bitmap != null) {
                processReceiptImage(bitmap, userComment)
            } else {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to load image for AI analysis") }
            }
        }
    }

    private fun saveTransaction(bypassIntervention: Boolean) {
        val baseCents = SeaweedMoney.parseMajorToMinor(_uiState.value.amount) ?: 0L
        val tipCents = if (_uiState.value.customTipAmount.isNotBlank()) {
            SeaweedMoney.parseMajorToMinor(_uiState.value.customTipAmount) ?: 0L
        } else {
            0L
        }
        val totalPositiveCents = baseCents + tipCents

        if (totalPositiveCents <= 0L || _uiState.value.category.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid amount and category") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val resolvedCategoryId = resolveCategoryId(_uiState.value.category)

            if (!bypassIntervention) {
                val cashFlowSummary = cashFlowRepository.getCurrentMonthSummary().firstOrNull()
                val impactMessage = cashFlowSummary?.let { summary ->
                    val newNet = summary.netBalanceCents - totalPositiveCents
                    val now = ZonedDateTime.now(clock)
                    val remainingDays = (YearMonth.from(now).lengthOfMonth() - now.dayOfMonth).coerceAtLeast(0)
                    val paceImpact = context.getString(
                        R.string.applications_seaweed_apps_mobile_features_transaction_impact_pace,
                        remainingDays
                    )
                    val netImpact = if (newNet < 0L) {
                        context.getString(
                            R.string.applications_seaweed_apps_mobile_features_transaction_impact_deficit,
                            CurrencyUtils.formatCents(-newNet)
                        )
                    } else {
                        context.getString(
                            R.string.applications_seaweed_apps_mobile_features_transaction_impact_savings,
                            CurrencyUtils.formatCents(totalPositiveCents)
                        )
                    }
                    "$paceImpact\n\n$netImpact"
                }

                val authStatus = spendingControlOrchestrator.interceptTransaction(
                    merchantName = _uiState.value.description.ifBlank { "New Purchase" },
                    amountCents = totalPositiveCents,
                    categoryId = resolvedCategoryId,
                    impactMessage = impactMessage
                )

                if (authStatus is TransactionStatus.Declined) {
                    PipelineGearLogger.d(PipelineGear.GEAR_8_DB_ENVELOPE, "GLOBAL") {
                        "Category '$resolvedCategoryId' maps to Envelope (spent > limit). Triggering InterventionDialog!"
                    }
                    _uiState.update { it.copy(isLoading = false) }
                    return@launch
                }
            }

            PipelineGearLogger.d(PipelineGear.GEAR_8_DB_ENVELOPE, "GLOBAL") {
                "Committed signed expense transaction locally"
            }

            val transaction = Transaction(
                id = UUID.randomUUID().toString(),
                amountCents = -totalPositiveCents,
                categoryId = resolvedCategoryId,
                description = _uiState.value.description.ifBlank { _uiState.value.category.trim() },
                timestamp = _uiState.value.transactionDate ?: clock.millis(),
                receiptUri = pendingScannedDocumentId ?: _uiState.value.receiptUri,
                defaultType = _uiState.value.importance
            )
            try {
                repository.addTransaction(transaction)
                pendingScannedDocumentId = null
                _uiState.update { it.copy(isSuccess = true, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    private suspend fun resolveCategoryDisplayName(rawCategory: String): String {
        val canonicalId = mapCanonicalCategoryToken(rawCategory) ?: rawCategory.trim()
        categoryRepository.getCategoryById(canonicalId)?.let { return it.name }
        categoryRepository.getCategoryByName(rawCategory.trim())?.let { return it.name }
        return rawCategory.trim()
    }

    private fun mapCanonicalCategoryToken(input: String): String? =
        when (input.trim().lowercase()) {
            "uncategorized", "general", "general_id", "other", "misc", "misc_id" -> "misc_id"
            "groceries", "food", "food_id" -> "food_id"
            "coffee", "lunch", "dining", "dining out", "restaurant", "dining_id" -> "dining_id"
            "utilities", "utilities_id" -> "utilities_id"
            "shopping", "shopping_id" -> "shopping_id"
            "housing", "rent", "housing_id" -> "housing_id"
            "health", "healthcare", "health_id" -> "health_id"
            else -> null
        }

    private suspend fun resolveCategoryId(categoryNameOrId: String): String {
        val input = categoryNameOrId.trim()

        categoryRepository.getCategoryById(input)?.let { return it.id }
        categoryRepository.getCategoryByName(input)?.let { return it.id }

        val mappedId = mapCanonicalCategoryToken(input)
        if (mappedId != null) {
            categoryRepository.getCategoryById(mappedId)?.let { return it.id }
        }

        if (input.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) || input.endsWith("_id")) {
            return categoryRepository.getCategoryById("misc_id")?.id ?: "misc_id"
        }

        val generatedId = UUID.randomUUID().toString()
        categoryRepository.saveCategory(
            Category(
                id = generatedId,
                name = input,
                defaultType = SpendingType.WANT,
                icon = "🏷️"
            )
        )
        return generatedId
    }
}
