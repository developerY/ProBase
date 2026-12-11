package com.zoewave.probase.photodo.mobile.features.tasks.ui

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.applications.photodo.db.repo.AppSettingsRepository
import com.zoewave.probase.photodo.mobile.core.ui.components.PhotoDoMainEvent
import com.zoewave.probase.photodo.mobile.core.ui.components.PhotoDoMainViewModel
import com.zoewave.probase.photodo.model.navigation.PhotoTodoRoute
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
class PhotoDoMainViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var appSettingsRepository: AppSettingsRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        appSettingsRepository = mockk(relaxed = true)
        every { appSettingsRepository.isAiEnabledFlow } returns flowOf(false)
        every { appSettingsRepository.themePreferenceFlow } returns flowOf("SYSTEM")
        every { appSettingsRepository.palettePreferenceFlow } returns flowOf("DEFAULT")
        every { appSettingsRepository.paneContrastFlow } returns flowOf("TINTED")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `navigating home to task detail persists json and restoring savedStateHandle restores backstack`() = runTest {
        val savedStateHandle = SavedStateHandle()
        val viewModel1 = PhotoDoMainViewModel(appSettingsRepository, savedStateHandle)
        val job1 = backgroundScope.launch { viewModel1.uiState.collect {} }
        advanceUntilIdle()

        viewModel1.onEvent(PhotoDoMainEvent.OnNavigateTo(PhotoTodoRoute.TaskDetail(101L, "Kitchen Renovation")))
        advanceUntilIdle()

        assertThat(viewModel1.uiState.value.currentRoute).isEqualTo(PhotoTodoRoute.TaskDetail(101L, "Kitchen Renovation"))
        job1.cancel()

        // Create new ViewModel with the same SavedStateHandle containing serialized JSON
        val viewModel2 = PhotoDoMainViewModel(appSettingsRepository, savedStateHandle)
        val job2 = backgroundScope.launch { viewModel2.uiState.collect {} }
        advanceUntilIdle()

        assertThat(viewModel2.uiState.value.currentRoute).isEqualTo(PhotoTodoRoute.TaskDetail(101L, "Kitchen Renovation"))
        job2.cancel()
    }

    @Test
    fun `corrupt json in savedStateHandle falls back cleanly to Home without crashing`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf("nav_backstack_json" to "{invalid_json_corrupt_payload}"))

        val viewModel = PhotoDoMainViewModel(appSettingsRepository, savedStateHandle)
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.currentRoute).isEqualTo(PhotoTodoRoute.Home)
        assertThat(viewModel.uiState.value.backStack).containsExactly(PhotoTodoRoute.Home)
        job.cancel()
    }

    @Test
    fun `tab hopping home to taskslist catA to home to root taskslist does not accumulate duplicate tab roots`() = runTest {
        val savedStateHandle = SavedStateHandle()
        val viewModel = PhotoDoMainViewModel(appSettingsRepository, savedStateHandle)
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val catA = PhotoTodoRoute.TasksList(categoryId = 1L, categoryName = "Work")
        val rootTasks = PhotoTodoRoute.TasksList(categoryId = null, categoryName = null)

        viewModel.onEvent(PhotoDoMainEvent.OnNavigateTo(catA))
        viewModel.onEvent(PhotoDoMainEvent.OnNavigateTo(PhotoTodoRoute.Home))
        viewModel.onEvent(PhotoDoMainEvent.OnNavigateTo(rootTasks))
        advanceUntilIdle()

        // Root TasksList should not be duplicated
        val stack = viewModel.uiState.value.backStack
        val rootTasksCount = stack.count { it is PhotoTodoRoute.TasksList && it.categoryId == null && it.prefilledAiDraft == null }
        assertThat(rootTasksCount).isEqualTo(1)
        job.cancel()
    }
}
