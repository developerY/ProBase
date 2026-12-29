package com.zoewave.probase.seaweed.mobile.transaction.ui

import android.content.Context
import com.zoewave.probase.features.ai.capture.data.ImageLoader
import com.zoewave.probase.seaweed.data.BudgetTargetRepository
import com.zoewave.probase.seaweed.data.CategoryRepository
import com.zoewave.probase.seaweed.data.SeaweedDataManagementService
import com.zoewave.probase.seaweed.data.TransactionRepository
import com.zoewave.probase.seaweed.data.finance.pipeline.DocumentPipelineOrchestrator
import com.zoewave.probase.seaweed.features.cashflow.domain.CashFlowRepository
import com.zoewave.probase.seaweed.features.cashflow.domain.CashFlowSummary
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.DecisionEngine
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.EnvelopeRepository
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.InterventionAction
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.InterventionFlowOrchestrator
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.SpendingDecision
import com.zoewave.probase.seaweed.features.spendingcontrol.domain.TransactionClassifier
import com.zoewave.probase.seaweed.model.Category
import com.zoewave.probase.seaweed.model.SpendingType
import com.zoewave.probase.seaweed.model.Transaction
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AddTransactionViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock = Clock.fixed(
        Instant.parse("2026-05-15T12:00:00Z"),
        ZoneId.of("UTC")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `SaveTransaction persists negative expense minor units and succeeds after Override intervention`() = runTest {
        val txRepo = mockk<TransactionRepository>(relaxed = true)
        val budgetRepo = mockk<BudgetTargetRepository>()
        val categoryRepo = mockk<CategoryRepository>()
        val imageLoader = mockk<ImageLoader>(relaxed = true)
        val docOrchestrator = mockk<DocumentPipelineOrchestrator>(relaxed = true)
        val decisionEngine = mockk<DecisionEngine>()
        val classifier = mockk<TransactionClassifier>(relaxed = true)
        val envelopeRepo = mockk<EnvelopeRepository>(relaxed = true)
        val cashFlowRepo = mockk<CashFlowRepository>()
        val dataMgmt = mockk<SeaweedDataManagementService>(relaxed = true)
        val context = mockk<Context>(relaxed = true)

        val diningCategory = Category("dining", "Dining", SpendingType.WANT, "🍽️")
        every { txRepo.getAllTransactions() } returns flowOf(emptyList())
        every { budgetRepo.getAllBudgets() } returns flowOf(emptyList())
        every { categoryRepo.getAllCategories() } returns flowOf(listOf(diningCategory))
        coEvery { categoryRepo.getCategoryById(any()) } returns null
        coEvery { categoryRepo.getCategoryByName("Dining") } returns diningCategory
        val mockSummary = mockk<CashFlowSummary>(relaxed = true)
        every { mockSummary.incomeCents } returns 400_000L
        every { mockSummary.projectedEndBalanceCents } returns 193_354L
        every { cashFlowRepo.getCurrentMonthSummary() } returns flowOf(mockSummary)
        every { context.getString(any(), *anyVararg()) } returns "Impact warning"
        every { context.getString(any()) } returns "Enter a valid amount"

        // Decline 42.50 (4250L) on Dining initially
        coEvery { decisionEngine.evaluateTransaction(4250L, "dining") } returns SpendingDecision.Declined(
            reason = "Dining envelope exceeded",
            envelopeId = "env_dining"
        )

        val orchestrator = InterventionFlowOrchestrator(decisionEngine, classifier, envelopeRepo)
        val vm = AddTransactionViewModel(
            repository = txRepo,
            budgetRepository = budgetRepo,
            categoryRepository = categoryRepo,
            imageLoader = imageLoader,
            documentPipelineOrchestrator = docOrchestrator,
            spendingControlOrchestrator = orchestrator,
            cashFlowRepository = cashFlowRepo,
            dataManagementService = dataMgmt,
            clock = fixedClock,
            context = context
        )

        vm.onEvent(AddTransactionUiEvent.AmountChanged("42.50"))
        vm.onEvent(AddTransactionUiEvent.CategoryChanged("Dining"))
        vm.onEvent(AddTransactionUiEvent.DescriptionChanged("Sushi Lunch"))
        vm.onEvent(AddTransactionUiEvent.ImportanceChanged(SpendingType.WANT))

        // First save triggers envelope decline -> must NOT persist yet
        vm.onEvent(AddTransactionUiEvent.SaveTransaction)
        coVerify(exactly = 0) { txRepo.addTransaction(any()) }

        // User chooses Override ("Spend Anyway") -> transaction immediately saves with NEGATIVE -4250L cents
        val savedSlot = slot<Transaction>()
        vm.onEvent(AddTransactionUiEvent.ResolveIntervention(InterventionAction.Override))

        coVerify(exactly = 1) { txRepo.addTransaction(capture(savedSlot)) }
        assertEquals(-4250L, savedSlot.captured.amountCents)
        assertEquals("dining", savedSlot.captured.categoryId)
        assertEquals("Sushi Lunch", savedSlot.captured.description)
    }
}
