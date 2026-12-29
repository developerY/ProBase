package com.zoewave.probase.seaweed.features.receiptcapture.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.core.util.network.NetworkStatsProvider
import com.zoewave.probase.features.ai.capture.data.ImageLoader
import com.zoewave.probase.core.data.repository.AiConfigurationSettings
import com.zoewave.probase.features.ai.vision.receipt.ReceiptOrchestrator
import com.zoewave.probase.core.util.CurrencyUtils
import com.zoewave.probase.seaweed.data.FinancialRepository
import com.zoewave.probase.seaweed.data.TransactionRepository
import com.zoewave.probase.seaweed.model.SpendingType
import com.zoewave.probase.seaweed.model.Transaction
import com.zoewave.probase.seaweed.features.receiptcapture.domain.SmartReceiptDraft
import com.zoewave.probase.seaweed.features.receiptcapture.ui.state.SmartReceiptUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class SmartReceiptViewModel @Inject constructor(
    private val orchestrator: ReceiptOrchestrator,
    private val aiSettings: AiConfigurationSettings,
    private val imageLoader: ImageLoader,
    private val networkStatsProvider: NetworkStatsProvider,
    private val transactionRepo: TransactionRepository,
    private val financialRepo: FinancialRepository,
    private val categoryRepo: com.zoewave.probase.seaweed.data.CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SmartReceiptUiState>(SmartReceiptUiState.Idle())
    val uiState: StateFlow<SmartReceiptUiState> = _uiState.asStateFlow()

    fun onUserCommentChanged(comment: String) {
        val currentState = _uiState.value
        if (currentState is SmartReceiptUiState.Idle) {
            _uiState.value = currentState.copy(userComment = comment)
        }
    }

    fun setCapturedUri(uri: String) {
        _uiState.value = SmartReceiptUiState.Idle(capturedUri = uri)
    }

    fun analyzeReceipt(uriString: String, userContext: String? = null) {
        viewModelScope.launch(Dispatchers.Default) {
            val netType = networkStatsProvider.getNetworkType()
            _uiState.value = SmartReceiptUiState.Loading(
                logs = listOf("Starting receipt analysis...", "Network: $netType"),
                networkSpeed = netType
            )
            
            val bitmap = imageLoader.loadBitmap(uriString)
            if (bitmap != null) {
                try {
                    val apiKey = aiSettings.getGeminiApiKey()
                    val modelName = aiSettings.aiModelFlow.firstOrNull()
                    val isUsingCloud = !apiKey.isNullOrBlank()
                    
                    val profile = financialRepo.getFinancialProfile().firstOrNull()
                    val financialContext = profile?.let {
                        val progressPct = kotlin.math.round(it.monthProgress * 100f).toInt()
                        "User current flexible money remaining: ${CurrencyUtils.formatCents(it.flexibleMoneyRemainingCents)}. " +
                        "Month progress: ${progressPct}%."
                    } ?: ""
                    
                    val combinedContext = listOfNotNull(userContext, financialContext).joinToString(". ")

                    _uiState.value = SmartReceiptUiState.Loading(
                        logs = listOf("Image loaded", "Engine: ${if (isUsingCloud) "Cloud ($modelName)" else "Local AI"}"),
                        isUsingCloud = isUsingCloud,
                        networkSpeed = netType
                    )

                    val result = orchestrator.processReceipt(bitmap, apiKey, modelName, combinedContext)
                    
                    _uiState.value = SmartReceiptUiState.Success(
                        draft = SmartReceiptDraft(
                            merchant = result.merchant,
                            total = result.total,
                            date = result.date,
                            category = result.category,
                            photoUri = uriString,
                            financialImpact = result.financialImpact
                        ),
                        engineUsed = result.engineUsed,
                        diagnostics = result.logs,
                        warnings = result.warnings
                    )
                } catch (e: Exception) {
                    _uiState.value = SmartReceiptUiState.Error(e.message ?: "Unknown error occurred")
                }
            } else {
                _uiState.value = SmartReceiptUiState.Error("Failed to load captured image.")
            }
        }
    }

    fun saveTransaction(draft: SmartReceiptDraft) {
        viewModelScope.launch {
            val amount = draft.total ?: 0.0
            val expenseCents = com.zoewave.probase.seaweed.model.finance.SeaweedMoney.expenseCentsFromMajor(amount)
            if (expenseCents >= 0L) return@launch
            val transaction = Transaction(
                id = UUID.randomUUID().toString(),
                amountCents = expenseCents,
                categoryId = resolveCategoryId(draft.category ?: "General"),
                description = draft.merchant ?: "Unknown Merchant",
                timestamp = System.currentTimeMillis(),
                receiptUri = draft.photoUri,
                defaultType = SpendingType.NEED
            )
            transactionRepo.addTransaction(transaction)
            _uiState.value = SmartReceiptUiState.Idle() // Reset after save
        }
    }

    fun reset() {
        _uiState.value = SmartReceiptUiState.Idle()
    }

    private suspend fun resolveCategoryId(categoryNameOrId: String): String {
        val input = categoryNameOrId.trim()
        
        val byId = categoryRepo.getCategoryById(input)
        if (byId != null) return byId.id
        
        val byName = categoryRepo.getCategoryByName(input)
        if (byName != null) return byName.id
        
        val lowerInput = input.lowercase()
        val mappedId = when {
            lowerInput in listOf("uncategorized", "general", "misc_id", "other", "misc", "misc_id") -> "misc_id"
            lowerInput in listOf("coffee", "dining", "restaurant", "food") -> "food_id"
            else -> null
        }
        
        if (mappedId != null) {
            val mappedExisting = categoryRepo.getCategoryById(mappedId)
            if (mappedExisting != null) return mappedExisting.id
        }

        if (input.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) || input.endsWith("_id")) {
            return "misc_id"
        }

        val generatedId = java.util.UUID.randomUUID().toString()
        categoryRepo.saveCategory(com.zoewave.probase.seaweed.model.Category(id = generatedId, name = input, defaultType = com.zoewave.probase.seaweed.model.SpendingType.WANT, icon = "🏷️"))
        return generatedId
    }
}

