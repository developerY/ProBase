package com.zoewave.probase.seaweed.features.spendingcontrol.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InterventionFlowOrchestrator @Inject constructor(
    private val decisionEngine: DecisionEngine,
    private val classifier: TransactionClassifier,
    private val repository: EnvelopeRepository
) {
    private val _interventionState = MutableStateFlow<InterventionState?>(null)
    val interventionState: StateFlow<InterventionState?> = _interventionState.asStateFlow()

    @Volatile
    private var approvedOverrideSignature: String? = null

    /**
     * Intercepts a transaction attempt before ledger persistence.
     *
     * Prioritizes the caller's resolved [categoryId] when provided, falling back to [classifier]
     * only when [categoryId] is blank.
     */
    suspend fun interceptTransaction(
        merchantName: String,
        amountCents: Long,
        categoryId: String? = null,
        impactMessage: String? = null
    ): TransactionStatus {
        val resolvedCategoryId = categoryId?.takeIf { it.isNotBlank() }
            ?: classifier.classify(AuthContext(merchantName, amountCents)).categoryId

        val signature = "$resolvedCategoryId:$amountCents"
        if (approvedOverrideSignature == signature) {
            approvedOverrideSignature = null
            return TransactionStatus.Approved
        }

        val decision = decisionEngine.evaluateTransaction(amountCents, resolvedCategoryId)

        return when (decision) {
            SpendingDecision.Approved -> TransactionStatus.Approved
            is SpendingDecision.Warning -> {
                TransactionStatus.ApprovedWithWarning(decision.message)
            }
            is SpendingDecision.Declined -> {
                val state = InterventionState(
                    merchantName = merchantName,
                    amountCents = amountCents,
                    categoryId = resolvedCategoryId,
                    envelopeId = decision.envelopeId,
                    reason = decision.reason,
                    impactMessage = impactMessage
                )
                _interventionState.value = state
                TransactionStatus.Declined(decision.reason)
            }
        }
    }

    suspend fun resolveIntervention(action: InterventionAction) {
        val currentState = _interventionState.value ?: return

        when (action) {
            InterventionAction.Override -> {
                approvedOverrideSignature = "${currentState.categoryId}:${currentState.amountCents}"
                _interventionState.value = null
            }
            is InterventionAction.MoveFunds -> {
                repository.moveFunds(
                    fromEnvelopeId = action.sourceEnvelopeId,
                    toEnvelopeId = currentState.envelopeId,
                    amountCents = currentState.amountCents
                )
                _interventionState.value = null
            }
            InterventionAction.Cancel -> {
                approvedOverrideSignature = null
                _interventionState.value = null
            }
        }
    }
}

data class InterventionState(
    val merchantName: String,
    val amountCents: Long,
    val categoryId: String,
    val envelopeId: String,
    val reason: String,
    val impactMessage: String? = null
)

sealed interface InterventionAction {
    data object Override : InterventionAction
    data class MoveFunds(val sourceEnvelopeId: String) : InterventionAction
    data object Cancel : InterventionAction
}

sealed interface TransactionStatus {
    data object Approved : TransactionStatus
    data class ApprovedWithWarning(val warning: String) : TransactionStatus
    data class Declined(val reason: String) : TransactionStatus
}
