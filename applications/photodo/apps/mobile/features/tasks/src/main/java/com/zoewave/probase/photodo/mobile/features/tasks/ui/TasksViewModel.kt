package com.zoewave.probase.photodo.mobile.features.tasks.ui

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.core.model.tasks.SmartTaskDraft
import com.zoewave.probase.applications.photodo.db.entity.CategoryEntity
import com.zoewave.probase.applications.photodo.db.entity.PhotoEntity
import com.zoewave.probase.applications.photodo.db.entity.ProjectEntity
import com.zoewave.probase.applications.photodo.db.entity.TaskEntity
import com.zoewave.probase.applications.photodo.db.repo.PhotoDoRepo
import com.zoewave.probase.photodo.mobile.features.tasks.ui.state.ProjectListUiModel
import com.zoewave.probase.photodo.mobile.features.tasks.ui.state.TaskDraftState
import com.zoewave.probase.photodo.mobile.features.tasks.ui.state.TasksUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModel @Inject constructor(
    private val repo: PhotoDoRepo,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _effects = Channel<TasksSideEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val _draftState = MutableStateFlow(TaskDraftState())
    val draftState: StateFlow<TaskDraftState> = _draftState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _requestedCategoryId = savedStateHandle.getStateFlow<Long?>("categoryId", null)
    private val _prefilledAiDraft = savedStateHandle.getStateFlow<SmartTaskDraft?>("prefilledAiDraft", null)
    private val _uiFlags = MutableStateFlow(UiFlags())

    init {
        // 🚀 AI HOOK: If we came from SmartCapture, open the sheet and prefill!
        viewModelScope.launch {
            _prefilledAiDraft.collect { aiDraft ->
                if (aiDraft != null) {
                    _uiFlags.update { it.copy(isAddListSheetOpen = true) }
                    _draftState.update { 
                        it.copy(
                            listTitle = aiDraft.taskName ?: "",
                            budgetInput = if (aiDraft.budget != null && aiDraft.budget!! > 0) aiDraft.budget.toString() else "",
                            newCategoryName = aiDraft.category ?: "",
                            pendingTaskItems = aiDraft.subTasks,
                            isFromAi = true
                        )
                    }
                    // Clear it so it doesn't re-open on config change
                    savedStateHandle["prefilledAiDraft"] = null
                }
            }
        }
    }

    fun setCategoryId(categoryId: Long) {
        savedStateHandle["categoryId"] = categoryId
    }

    private data class UiFlags(
        val isAddCategorySheetOpen: Boolean = false,
        val isAddListSheetOpen: Boolean = false,
        val isAddTaskItemSheetOpen: Boolean = false,
        val isAddPhotoSheetOpen: Boolean = false,
        val isQuickProjectSheetOpen: Boolean = false,
        val quickProjectCategoryOverride: String? = null,
        val fabMenuExpanded: Boolean = false,
        val showDeleteConfirmation: Boolean = false,
        val projectToDelete: ProjectListUiModel? = null
    )

    val uiState: StateFlow<TasksUiState> = combine(
        _requestedCategoryId.flatMapLatest { requestedId ->
            if (requestedId != null) {
                repo.getCategoriesWithProjectsAndTasks().map { allData ->
                    val targetData = allData.find { it.category.categoryId == requestedId }
                    if (targetData != null) {
                        val mappedProjects = targetData.projects.map { projectWithTasks ->
                            val project = projectWithTasks.project
                            val tasks = projectWithTasks.tasks
                            ProjectListUiModel(
                                projectId = project.projectId,
                                title = project.name,
                                categoryName = targetData.category.name,
                                isFavorite = project.isFavorite,
                                isUrgent = project.isUrgent,
                                currentSpend = project.currentSpend,
                                projectBudget = project.projectBudget,
                                dueDateMillis = project.dueDate,
                                doneTasksCount = tasks.count { it.isChecked },
                                totalTasksCount = tasks.size,
                                thumbnailUri = projectWithTasks.photos.firstOrNull()?.photoUri
                            )
                        }
                        SmartDbResult(targetData.category.categoryId, targetData.category.name, mappedProjects, false)
                    } else {
                        SmartDbResult(null, "Category Not Found", emptyList(), true)
                    }
                }
            } else {
                repo.getCategoriesWithProjectsAndTasks().map { allData ->
                    if (allData.isEmpty()) {
                        SmartDbResult(null, "No Categories Yet", emptyList(), true)
                    } else {
                        val firstData = allData.first()
                        val mappedProjects = firstData.projects.map { projectWithTasks ->
                            val project = projectWithTasks.project
                            val tasks = projectWithTasks.tasks
                            ProjectListUiModel(
                                projectId = project.projectId,
                                title = project.name,
                                categoryName = firstData.category.name,
                                isFavorite = project.isFavorite,
                                isUrgent = project.isUrgent,
                                currentSpend = project.currentSpend,
                                projectBudget = project.projectBudget,
                                dueDateMillis = project.dueDate,
                                doneTasksCount = tasks.count { it.isChecked },
                                totalTasksCount = tasks.size,
                                thumbnailUri = projectWithTasks.photos.firstOrNull()?.photoUri
                            )
                        }
                        SmartDbResult(firstData.category.categoryId, firstData.category.name, mappedProjects, false)
                    }
                }
            }
        },
        _draftState,
        _uiFlags
    ) { dbResult, draft, flags ->
        TasksUiState(
            isLoading = false,
            categoryId = dbResult.categoryId,
            categoryName = dbResult.categoryName,
            projectLists = dbResult.projectLists,
            isNoCategoriesYet = dbResult.isNoCategoriesYet,
            draftState = draft,
            isAddCategorySheetOpen = flags.isAddCategorySheetOpen,
            isAddListSheetOpen = flags.isAddListSheetOpen,
            isAddTaskItemSheetOpen = flags.isAddTaskItemSheetOpen,
            isAddPhotoSheetOpen = flags.isAddPhotoSheetOpen,
            isQuickProjectSheetOpen = flags.isQuickProjectSheetOpen,
            quickProjectCategoryOverride = flags.quickProjectCategoryOverride,
            fabMenuExpanded = flags.fabMenuExpanded,
            showDeleteConfirmation = flags.showDeleteConfirmation,
            projectToDelete = flags.projectToDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TasksUiState(isLoading = true)
    )

    fun onEvent(event: TasksEvent) {
        when (event) {
            is TasksEvent.OnTaskToggled -> updateTask(event.taskId, event.isCompleted)
            is TasksEvent.OnClearDatabaseClicked -> viewModelScope.launch { repo.clearAllData() }
            is TasksEvent.OnDeleteCategoryClicked -> {
                viewModelScope.launch {
                    val category = repo.getCategoryById(event.categoryId).first()
                    if (category != null) {
                        repo.deleteCategory(category)
                        _effects.send(TasksSideEffect.NavigateBack)
                    }
                }
            }

            is TasksEvent.OnDraftTitleChanged -> _draftState.update { it.copy(listTitle = event.title) }
            is TasksEvent.OnDraftCategoryNameChanged -> _draftState.update { it.copy(newCategoryName = event.name) }
            is TasksEvent.OnDraftChecklistItemAdded -> _draftState.update { it.copy(pendingTaskItems = it.pendingTaskItems + event.itemText) }
            is TasksEvent.OnDraftCategorySelected -> _draftState.update { it.copy(selectedCategoryId = event.categoryId) }
            is TasksEvent.OnDraftPhotoAttached -> _draftState.update { it.copy(pendingPhotoUris = it.pendingPhotoUris + event.uri) }
            is TasksEvent.OnSaveDraftClicked -> saveDraftToDatabase()

            is TasksEvent.OnAddCategoryClicked -> _uiFlags.update { it.copy(isAddCategorySheetOpen = true) }
            is TasksEvent.OnAddListClicked -> _uiFlags.update { it.copy(isAddListSheetOpen = true) }
            is TasksEvent.OnAddTaskItemClicked -> _uiFlags.update { it.copy(isAddTaskItemSheetOpen = true) }
            is TasksEvent.OnAddPhotoClicked -> _uiFlags.update { it.copy(isAddPhotoSheetOpen = true) }
            is TasksEvent.OnAddQuickProjectClicked -> _uiFlags.update { 
                it.copy(
                    isQuickProjectSheetOpen = true,
                    quickProjectCategoryOverride = event.overrideCategoryName
                ) 
            }

            is TasksEvent.OnDismissBottomSheet -> {
                _uiFlags.update {
                    it.copy(
                        isAddCategorySheetOpen = false,
                        isAddListSheetOpen = false,
                        isAddTaskItemSheetOpen = false,
                        isAddPhotoSheetOpen = false,
                        isQuickProjectSheetOpen = false,
                        quickProjectCategoryOverride = null
                    )
                }
            }

            is TasksEvent.OnProjectClicked -> {}

            is TasksEvent.OnToggleProjectFavorite -> {
                viewModelScope.launch {
                    repo.updateProjectFavorite(event.projectId, event.isFavorite)
                }
            }

            is TasksEvent.OnToggleProjectUrgent -> {
                viewModelScope.launch {
                    repo.updateProjectUrgency(event.projectId, event.isUrgent)
                }
            }

            is TasksEvent.OnAddList -> {
                val currentCategoryId = uiState.value.categoryId ?: return
                viewModelScope.launch {
                    val newProject = ProjectEntity(
                        categoryId = currentCategoryId,
                        name = event.toString()
                    )
                    repo.upsertProject(newProject)
                    onEvent(TasksEvent.OnDismissBottomSheet)
                }
            }

            is TasksEvent.OnDeleteProject -> {
                viewModelScope.launch {
                    repo.deleteProjectById(event.projectId)
                }
            }

            is TasksEvent.OnCreateFromTemplate -> {
                viewModelScope.launch {
                    // 1. We need the Category ID to save the project.
                    // Assuming your Repo has a way to find or create a category by name:
                    val categoryId = repo.getOrCreateCategoryByName(event.template.categoryName)

                    // 2. Create the Project Entity
                    val newProject = ProjectEntity(
                        categoryId = categoryId,
                        name = event.template.title,
                        projectBudget = event.template.defaultBudget,
                        currentSpend = 0.0,
                        isUrgent = false,
                        isFavorite = false
                    )

                    // 3. Insert into Room (this returns the new unique ID!)
                    val newProjectId = repo.upsertProject(newProject)

                    // 4. (Optional but recommended) Trigger a UI Effect to navigate
                    // straight to the new TaskDetailScreen using this newProjectId!
                }
            }

            is TasksEvent.OnDraftBudgetChanged -> _draftState.update { it.copy(budgetInput = event.budgetInput) }
            is TasksEvent.OnAdjustDraftBudget -> {
                _draftState.update { state ->
                    val currentBudget = state.budgetInput.toDoubleOrNull() ?: 0.0
                    val newBudget = (currentBudget + event.adjustment).coerceAtLeast(0.0)
                    // If it's a whole number, drop the .0 for a cleaner string
                    val formattedBudget = if (newBudget % 1 == 0.0) {
                        newBudget.toLong().toString()
                    } else {
                        newBudget.toString()
                    }
                    state.copy(budgetInput = formattedBudget)
                }
            }
            is TasksEvent.OnDraftDueDateChanged -> _draftState.update { it.copy(dueDateMillis = event.timestamp) }

            is TasksEvent.OnAddQuickProject -> {
                viewModelScope.launch {
                    // 1. Get or Create Category (Use override if present, otherwise template default)
                    // If no categories exist, default to "Default" category.
                    val targetCategory = uiState.value.quickProjectCategoryOverride 
                        ?: if (uiState.value.isNoCategoriesYet) "Default" else event.categoryName

                    val categoryId = repo.getOrCreateCategoryByName(targetCategory)

                    // 2. Handle Name Collision (Appending a number)
                    // We need to fetch all projects to check for global name collisions or just in this category?
                    // Let's stick to the current view's list for now as a "quick" check.
                    val existingProjects = uiState.value.projectLists.map { it.title }
                    var finalName = event.name
                    var counter = 1
                    while (existingProjects.contains(finalName)) {
                        finalName = "${event.name} $counter"
                        counter++
                    }

                    // 3. Create Project
                    val newProject = ProjectEntity(
                        categoryId = categoryId,
                        name = finalName,
                        projectBudget = event.budget
                    )
                    val generatedProjectId = repo.upsertProject(newProject)

                    // 4. Add Default Task
                    repo.upsertTask(
                        TaskEntity(
                            projectId = generatedProjectId,
                            text = "${event.name} quick task",
                            isChecked = false
                        )
                    )

                    onEvent(TasksEvent.OnDismissBottomSheet)
                }
            }

            is TasksEvent.OnSaveSmartDraft -> {
                viewModelScope.launch {
                    val draft = event.draft
                    val timestamp = System.currentTimeMillis()

                    // 1. Get or Create Category
                    val categoryName = draft.category?.ifBlank { "Smart Capture" } ?: "Smart Capture"
                    val categoryId = repo.getOrCreateCategoryByName(categoryName)

                    // 2. Create Project
                    val newProject = ProjectEntity(
                        categoryId = categoryId,
                        name = draft.taskName?.ifBlank { "New Smart Project" } ?: "New Smart Project",
                        projectBudget = draft.budget ?: 0.0,
                        notes = draft.projectName // Use projectName as notes if present
                    )
                    val projectId = repo.upsertProject(newProject)

                    // 3. Add Sub-tasks
                    draft.subTasks.forEach { subTaskText ->
                        repo.upsertTask(
                            TaskEntity(
                                projectId = projectId,
                                text = subTaskText,
                                isChecked = false
                            )
                        )
                    }

                    // 4. Attach Photo
                    draft.photoUri?.let { uri ->
                        repo.upsertPhoto(
                            PhotoEntity(
                                projectId = projectId,
                                photoUri = uri,
                                timestamp = timestamp
                            )
                        )
                    }

                    // 5. Trigger Navigation Side Effect
                    _effects.send(TasksSideEffect.ProjectCreated(projectId, newProject.name))
                }
            }

            is TasksEvent.OnFabMenuToggle -> {
                _uiFlags.update { it.copy(fabMenuExpanded = event.expanded) }
            }

            is TasksEvent.OnShowDeleteCategoryConfirmation -> {
                _uiFlags.update { it.copy(showDeleteConfirmation = event.show) }
            }

            is TasksEvent.OnProjectToDeleteChanged -> {
                _uiFlags.update { it.copy(projectToDelete = event.project) }
            }
        }
    }

    private fun saveDraftToDatabase() {
        val draft = _draftState.value
        if (draft.listTitle.isBlank()) return
        if (_isSaving.value) return
        _isSaving.value = true

        viewModelScope.launch {
            try {
                val timestamp = System.currentTimeMillis()

                // ENHANCEMENT: Use the Smart Default Category ID if they didn't pick one in the draft!
                val categoryId: Long = when {
                    draft.selectedCategoryId != null -> draft.selectedCategoryId
                    uiState.value.categoryId != null -> uiState.value.categoryId!!
                    else -> {
                        val newCat = CategoryEntity(name = draft.newCategoryName.ifBlank { CategoryEntity.DEFAULT_CATEGORY_NAME })
                        repo.upsertCategory(newCat) // This returns the new ID  
                    }
                }

                val rawBudget = draft.budgetInput.toDoubleOrNull() ?: 0.0
                val validBudget = if (rawBudget.isFinite()) rawBudget.coerceAtLeast(0.0) else 0.0

                val newProject = ProjectEntity(
                    categoryId = categoryId,
                    name = draft.listTitle,
                    projectBudget = validBudget,
                    dueDate = draft.dueDateMillis
                )

                val generatedProjectId: Long = repo.upsertProject(newProject)

                // Insert Task Items
                draft.pendingTaskItems.forEach { itemText ->
                    repo.upsertTask(TaskEntity(projectId = generatedProjectId, text = itemText, isChecked = false))
                }

                // Insert Photos
                draft.pendingPhotoUris.forEach { uri ->
                    repo.upsertPhoto(PhotoEntity(projectId = generatedProjectId, photoUri = uri, timestamp = timestamp))
                }

                // Clear the draft so the UI closes the Bottom Sheet cleanly
                _draftState.update { TaskDraftState() }
                onEvent(TasksEvent.OnDismissBottomSheet)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                runCatching { Log.e("PhotoDoTasksViewModel", "Error saving draft to database", e) }
            } finally {
                _isSaving.value = false
            }
        }
    }

    private fun updateTask(taskId: Long, isCompleted: Boolean) {
        viewModelScope.launch {
            val task = repo.getTaskById(taskId)
            if (task != null) {
                repo.updateTask(task.copy(isChecked = isCompleted))
            }
        }
    }
}

private data class SmartDbResult(
    val categoryId: Long?,
    val categoryName: String,
    val projectLists: List<ProjectListUiModel>,
    val isNoCategoriesYet: Boolean
)