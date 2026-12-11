package com.zoewave.probase.photodo.mobile.core.ui.components

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.applications.photodo.db.repo.AppSettingsRepository
import com.zoewave.probase.photodo.model.navigation.PhotoTodoRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

private const val KEY_BACKSTACK_JSON = "nav_backstack_json"

@HiltViewModel
class PhotoDoMainViewModel @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }

    private val _backStack = MutableStateFlow<List<PhotoTodoRoute>>(
        restoreBackstack(savedStateHandle.get<String>(KEY_BACKSTACK_JSON))
    )

    private fun restoreBackstack(savedJson: String?): List<PhotoTodoRoute> {
        if (savedJson.isNullOrBlank()) return listOf(PhotoTodoRoute.Home)
        val restored = runCatching {
            json.decodeFromString<List<PhotoTodoRoute>>(savedJson)
        }.getOrNull()

        if (restored.isNullOrEmpty()) return listOf(PhotoTodoRoute.Home)

        // Filter out or pop transient camera routes from top of restored stack
        var cleaned = restored.filterNot { it is PhotoTodoRoute.Camera || it is PhotoTodoRoute.SmartCapture }
        if (cleaned.isEmpty()) cleaned = listOf(PhotoTodoRoute.Home)
        return cleaned
    }

    private fun saveBackstack(stack: List<PhotoTodoRoute>) {
        runCatching {
            val jsonStr = json.encodeToString(stack)
            savedStateHandle[KEY_BACKSTACK_JSON] = jsonStr
        }
    }

    val uiState: StateFlow<PhotoDoMainUiState> = combine(
        appSettingsRepository.isAiEnabledFlow,
        appSettingsRepository.themePreferenceFlow,
        appSettingsRepository.palettePreferenceFlow,
        appSettingsRepository.paneContrastFlow,
        _backStack
    ) { isAiEnabled, theme, palette, contrast, backStack ->
        PhotoDoMainUiState(
            isAiEnabled = isAiEnabled,
            theme = theme,
            palette = palette,
            paneContrast = contrast,
            backStack = backStack,
            currentRoute = backStack.lastOrNull() ?: PhotoTodoRoute.Home
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PhotoDoMainUiState()
    )

    fun onEvent(event: PhotoDoMainEvent) {
        when (event) {
            is PhotoDoMainEvent.OnNavigateTo -> {
                _backStack.update { currentStack ->
                    val newStack = navigateToRoute(currentStack, event.route)
                    saveBackstack(newStack)
                    newStack
                }
            }
            PhotoDoMainEvent.OnNavigateBack -> {
                _backStack.update { currentStack ->
                    val newStack = if (currentStack.size > 1) currentStack.dropLast(1) else currentStack
                    saveBackstack(newStack)
                    newStack
                }
            }
        }
    }

    private fun navigateToRoute(currentStack: List<PhotoTodoRoute>, target: PhotoTodoRoute): List<PhotoTodoRoute> {
        if (target == PhotoTodoRoute.Home) {
            return listOf(PhotoTodoRoute.Home)
        }

        // Tab-root deduplication (R2-13)
        val isRootTasksList = target is PhotoTodoRoute.TasksList && target.categoryId == null && target.prefilledAiDraft == null
        val isSettings = target is PhotoTodoRoute.Settings

        if (isSettings) {
            val filtered = currentStack.filter { it !is PhotoTodoRoute.Settings }
            return filtered + PhotoTodoRoute.Settings
        }

        if (isRootTasksList) {
            val filtered = currentStack.filterNot {
                it is PhotoTodoRoute.TasksList && it.categoryId == null && it.prefilledAiDraft == null
            }
            return filtered + target
        }

        if (target == currentStack.lastOrNull()) {
            return currentStack
        }

        return currentStack + target
    }
}

data class PhotoDoMainUiState(
    val isAiEnabled: Boolean = false,
    val theme: String = "SYSTEM",
    val palette: String = "DEFAULT",
    val paneContrast: String = "TINTED",
    val backStack: List<PhotoTodoRoute> = listOf(PhotoTodoRoute.Home),
    val currentRoute: PhotoTodoRoute = PhotoTodoRoute.Home
)

sealed interface PhotoDoMainEvent {
    data class OnNavigateTo(val route: PhotoTodoRoute) : PhotoDoMainEvent
    data object OnNavigateBack : PhotoDoMainEvent
}
