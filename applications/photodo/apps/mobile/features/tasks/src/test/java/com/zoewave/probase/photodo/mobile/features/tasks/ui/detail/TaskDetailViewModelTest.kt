package com.zoewave.probase.photodo.mobile.features.tasks.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.applications.photodo.db.entity.ExpenseEntity
import com.zoewave.probase.applications.photodo.db.entity.ProjectDetails
import com.zoewave.probase.applications.photodo.db.entity.ProjectEntity
import com.zoewave.probase.applications.photodo.db.repo.AppSettingsRepository
import com.zoewave.probase.applications.photodo.db.repo.PhotoDoRepo
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskDetailViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var photoDoRepo: PhotoDoRepo
    private lateinit var appSettingsRepository: AppSettingsRepository
    private lateinit var viewModel: TaskDetailViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        photoDoRepo = mockk(relaxed = true)
        appSettingsRepository = mockk(relaxed = true)

        every { photoDoRepo.getProjectDetails(any()) } returns flowOf(null)
        every { appSettingsRepository.isAiEnabledFlow } returns flowOf(false)
        every { appSettingsRepository.animationsEnabledFlow } returns flowOf(true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test details state is loaded`() = runTest {
        val projectId = 1L
        val initialProject = ProjectEntity(projectId = projectId, categoryId = 1, name = "Test", currentSpend = 100.0)
        val projectDetails = ProjectDetails(project = initialProject, tasks = emptyList(), photos = emptyList(), expenses = emptyList())
        
        every { photoDoRepo.getProjectDetails(projectId) } returns flowOf(projectDetails)
        
        viewModel = TaskDetailViewModel(photoDoRepo, appSettingsRepository, SavedStateHandle(mapOf("projectId" to projectId)))
        
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.loadTaskDetails(projectId)
        advanceUntilIdle()
        
        val state = viewModel.uiState.value
        assertThat(state.loadState).isInstanceOf(DetailLoadState.Success::class.java)
        job.cancel()
    }

    @Test
    fun `expense validation rejects blank description or non-positive amount`() = runTest {
        val projectId = 1L
        val initialProject = ProjectEntity(projectId = projectId, categoryId = 1, name = "Test", currentSpend = 0.0)
        val projectDetails = ProjectDetails(project = initialProject, tasks = emptyList(), photos = emptyList(), expenses = emptyList())
        every { photoDoRepo.getProjectDetails(projectId) } returns flowOf(projectDetails)

        viewModel = TaskDetailViewModel(photoDoRepo, appSettingsRepository, SavedStateHandle(mapOf("projectId" to projectId)))
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        // Blank desc and 0 amount
        viewModel.onEvent(TaskDetailEvent.OnAddExpenseClicked(description = "", amount = 0.0))
        advanceUntilIdle()

        coVerify(exactly = 0) { photoDoRepo.upsertExpense(any()) }
        job.cancel()
    }

    @Test
    fun `quick minus at 0 spend is a no-op`() = runTest {
        val projectId = 1L
        val initialProject = ProjectEntity(projectId = projectId, categoryId = 1, name = "Test", currentSpend = 0.0)
        val projectDetails = ProjectDetails(project = initialProject, tasks = emptyList(), photos = emptyList(), expenses = emptyList())
        every { photoDoRepo.getProjectDetails(projectId) } returns flowOf(projectDetails)

        viewModel = TaskDetailViewModel(photoDoRepo, appSettingsRepository, SavedStateHandle(mapOf("projectId" to projectId)))
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        // Quick minus -10.0 when spend == 0.0
        viewModel.onEvent(TaskDetailEvent.OnAddExpenseClicked(description = "Quick Edit (-)", amount = -10.0))
        advanceUntilIdle()

        coVerify(exactly = 0) { photoDoRepo.upsertExpense(any()) }
        job.cancel()
    }

    @Test
    fun `quick minus of 10 when current spend is 4 clamps recorded expense to minus 4 and leaves spend at 0`() = runTest {
        val projectId = 1L
        val initialProject = ProjectEntity(projectId = projectId, categoryId = 1, name = "Test", currentSpend = 4.0)
        val projectDetails = ProjectDetails(project = initialProject, tasks = emptyList(), photos = emptyList(), expenses = emptyList())
        every { photoDoRepo.getProjectDetails(projectId) } returns flowOf(projectDetails)

        viewModel = TaskDetailViewModel(photoDoRepo, appSettingsRepository, SavedStateHandle(mapOf("projectId" to projectId)))
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onEvent(TaskDetailEvent.OnAddExpenseClicked(description = "Quick Edit (-)", amount = -10.0))
        advanceUntilIdle()

        // Upsert expense recorded as -4.0
        coVerify(exactly = 1) {
            photoDoRepo.upsertExpense(match { it.amount == -4.0 && it.description == "Quick Edit (-)" })
        }
        // Project spend updated to 0.0
        coVerify(exactly = 1) {
            photoDoRepo.updateProject(match { it.currentSpend == 0.0 })
        }
        job.cancel()
    }

    @Test
    fun `quick plus entry uses non-blank default description`() = runTest {
        val projectId = 1L
        val initialProject = ProjectEntity(projectId = projectId, categoryId = 1, name = "Test", currentSpend = 0.0)
        val projectDetails = ProjectDetails(project = initialProject, tasks = emptyList(), photos = emptyList(), expenses = emptyList())
        every { photoDoRepo.getProjectDetails(projectId) } returns flowOf(projectDetails)

        viewModel = TaskDetailViewModel(photoDoRepo, appSettingsRepository, SavedStateHandle(mapOf("projectId" to projectId)))
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onEvent(TaskDetailEvent.OnAddExpenseClicked(description = "Quick Edit (+)", amount = 5.0))
        advanceUntilIdle()

        coVerify(exactly = 1) {
            photoDoRepo.upsertExpense(match { it.amount == 5.0 && it.description.isNotBlank() })
        }
        job.cancel()
    }
}
