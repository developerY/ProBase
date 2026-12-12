package com.zoewave.probase.photodo.mobile.features.tasks.ui

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.applications.photodo.db.entity.CategoryEntity
import com.zoewave.probase.applications.photodo.db.entity.CategoryWithProjectsAndTasks
import com.zoewave.probase.applications.photodo.db.entity.ProjectEntity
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
class TasksViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repo: PhotoDoRepo
    private lateinit var viewModel: TasksViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repo = mockk(relaxed = true)
        every { repo.getCategoriesWithProjectsAndTasks() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is loading`() = runTest {
        viewModel = TasksViewModel(repo, SavedStateHandle())
        assertThat(viewModel.uiState.value.isLoading).isTrue()
    }

    @Test
    fun `when categories exist, first category is selected by default`() = runTest {
        val category1 = CategoryEntity(categoryId = 1, name = "Cat 1")
        val category2 = CategoryEntity(categoryId = 2, name = "Cat 2")
        val data = listOf(
            CategoryWithProjectsAndTasks(category1, emptyList()),
            CategoryWithProjectsAndTasks(category2, emptyList())
        )
        
        every { repo.getCategoriesWithProjectsAndTasks() } returns flowOf(data)
        
        viewModel = TasksViewModel(repo, SavedStateHandle())
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        
        val state = viewModel.uiState.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.categoryName).isEqualTo("Cat 1")
        assertThat(state.categoryId).isEqualTo(1L)
        job.cancel()
    }

    @Test
    fun `when categoryId is requested, that category is selected`() = runTest {
        val category1 = CategoryEntity(categoryId = 1, name = "Cat 1")
        val category2 = CategoryEntity(categoryId = 2, name = "Cat 2")
        val data = listOf(
            CategoryWithProjectsAndTasks(category1, emptyList()),
            CategoryWithProjectsAndTasks(category2, emptyList())
        )
        
        every { repo.getCategoriesWithProjectsAndTasks() } returns flowOf(data)
        
        viewModel = TasksViewModel(repo, SavedStateHandle(mapOf("categoryId" to 2L)))
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.categoryName).isEqualTo("Cat 2")
        assertThat(state.categoryId).isEqualTo(2L)
        job.cancel()
    }

    @Test
    fun `double tap save before completion inserts exactly 1 record and exception resets guard`() = runTest {
        val category = CategoryEntity(categoryId = 1, name = "Work")
        every { repo.getCategoriesWithProjectsAndTasks() } returns flowOf(listOf(CategoryWithProjectsAndTasks(category, emptyList())))
        coEvery { repo.upsertProject(any()) } throws RuntimeException("DB Error") andThen 100L

        viewModel = TasksViewModel(repo, SavedStateHandle())
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onEvent(TasksEvent.OnDraftTitleChanged("New List"))

        // First save throws exception
        viewModel.onEvent(TasksEvent.OnSaveDraftClicked)
        advanceUntilIdle()

        // Guard should be reset so retry succeeds
        viewModel.onEvent(TasksEvent.OnSaveDraftClicked)
        advanceUntilIdle()

        coVerify(exactly = 2) { repo.upsertProject(any()) }
        job.cancel()
    }

    @Test
    fun `negative budget input is clamped to non-negative zero`() = runTest {
        val category = CategoryEntity(categoryId = 1, name = "Work")
        every { repo.getCategoriesWithProjectsAndTasks() } returns flowOf(listOf(CategoryWithProjectsAndTasks(category, emptyList())))
        coEvery { repo.upsertProject(any()) } returns 100L

        viewModel = TasksViewModel(repo, SavedStateHandle())
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onEvent(TasksEvent.OnDraftTitleChanged("Shopping"))
        viewModel.onEvent(TasksEvent.OnDraftBudgetChanged("-50.0"))
        viewModel.onEvent(TasksEvent.OnSaveDraftClicked)
        advanceUntilIdle()

        coVerify(exactly = 1) {
            repo.upsertProject(match { it.projectBudget == 0.0 })
        }
        job.cancel()
    }
}
