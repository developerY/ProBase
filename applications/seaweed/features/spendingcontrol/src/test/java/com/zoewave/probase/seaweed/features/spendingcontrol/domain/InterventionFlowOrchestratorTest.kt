package com.zoewave.probase.seaweed.features.spendingcontrol.domain

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InterventionFlowOrchestratorTest {

    @Test
    fun `interceptTransaction prioritizes caller categoryId over mock classifier and breaks Override loop`() = runTest {
        val decisionEngine = mockk<DecisionEngine>()
        val classifier = mockk<TransactionClassifier>()
        val envelopeRepository = mockk<EnvelopeRepository>(relaxed = true)

        coEvery {
            decisionEngine.evaluateTransaction(amountCents = 15_000L, categoryId = "dining")
        } returns SpendingDecision.Declined(
            reason = "Exceeds Dining envelope by $50.00",
            envelopeId = "env_dining"
        )

        val orchestrator = InterventionFlowOrchestrator(
            decisionEngine = decisionEngine,
            classifier = classifier,
            repository = envelopeRepository
        )

        // 1. Initial attempt with explicit categoryId ("dining") is declined and populates interventionState
        val firstStatus = orchestrator.interceptTransaction(
            merchantName = "Neighborhood Bistro",
            amountCents = 15_000L,
            categoryId = "dining",
            impactMessage = "Reduces savings by 5%"
        )
        assertTrue(firstStatus is TransactionStatus.Declined)
        assertNotNull(orchestrator.interventionState.value)
        assertEquals("dining", orchestrator.interventionState.value?.categoryId)
        coVerify(exactly = 0) { classifier.classify(any()) }

        // 2. User selects "Spend Anyway" (Override) -> retry with identical category & amount is Approved
        orchestrator.resolveIntervention(InterventionAction.Override)
        assertNull(orchestrator.interventionState.value)

        val overrideRetryStatus = orchestrator.interceptTransaction(
            merchantName = "Neighborhood Bistro",
            amountCents = 15_000L,
            categoryId = "dining"
        )
        assertEquals(TransactionStatus.Approved, overrideRetryStatus)

        // 3. One-shot override token is consumed; a subsequent transaction is evaluated normally again
        val subsequentStatus = orchestrator.interceptTransaction(
            merchantName = "Neighborhood Bistro",
            amountCents = 15_000L,
            categoryId = "dining"
        )
        assertTrue(subsequentStatus is TransactionStatus.Declined)
    }

    @Test
    fun `resolveIntervention MoveFunds transfers shortfall into target envelope`() = runTest {
        val decisionEngine = mockk<DecisionEngine>()
        val classifier = mockk<TransactionClassifier>()
        val envelopeRepository = mockk<EnvelopeRepository>(relaxed = true)

        coEvery {
            decisionEngine.evaluateTransaction(amountCents = 8_000L, categoryId = "shopping")
        } returns SpendingDecision.Declined(
            reason = "Shopping limit reached",
            envelopeId = "env_shopping"
        )

        val orchestrator = InterventionFlowOrchestrator(
            decisionEngine = decisionEngine,
            classifier = classifier,
            repository = envelopeRepository
        )

        orchestrator.interceptTransaction(
            merchantName = "Bookstore",
            amountCents = 8_000L,
            categoryId = "shopping"
        )
        orchestrator.resolveIntervention(InterventionAction.MoveFunds(sourceEnvelopeId = "env_fun"))

        coVerify(exactly = 1) {
            envelopeRepository.moveFunds(
                fromEnvelopeId = "env_fun",
                toEnvelopeId = "env_shopping",
                amountCents = 8_000L
            )
        }
        assertNull(orchestrator.interventionState.value)
    }
}
