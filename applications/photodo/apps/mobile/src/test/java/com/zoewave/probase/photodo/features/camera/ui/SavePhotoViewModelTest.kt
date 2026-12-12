package com.zoewave.probase.photodo.features.camera.ui

import com.zoewave.probase.applications.photodo.db.entity.CategoryEntity
import com.zoewave.probase.applications.photodo.db.entity.CategoryWithProjects
import com.zoewave.probase.applications.photodo.db.entity.CategoryWithProjectsAndTasks
import com.zoewave.probase.applications.photodo.db.entity.ExpenseEntity
import com.zoewave.probase.applications.photodo.db.entity.PhotoEntity
import com.zoewave.probase.applications.photodo.db.entity.ProjectDetails
import com.zoewave.probase.applications.photodo.db.entity.ProjectEntity
import com.zoewave.probase.applications.photodo.db.entity.ProjectWithPhotos
import com.zoewave.probase.applications.photodo.db.entity.TaskEntity
import com.zoewave.probase.applications.photodo.db.repo.PhotoDoRepo
import com.zoewave.probase.photodo.features.camera.domain.AddPhotoToTaskUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Before
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SavePhotoViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }


    private class FakePhotoDoRepo : PhotoDoRepo {
        val categories = mutableListOf<CategoryEntity>()
        val projects = mutableListOf<ProjectEntity>()
        val tasks = mutableListOf<TaskEntity>()
        val photos = mutableListOf<PhotoEntity>()
        var lastUpdatedProject: ProjectEntity? = null
        var lastUpsertedProject: ProjectEntity? = null

        override suspend fun upsertCategory(category: CategoryEntity): Long {
            categories.add(category)
            return categories.size.toLong()
        }
        override suspend fun deleteCategory(category: CategoryEntity) {
            categories.remove(category)
        }
        override fun getAllCategories(): Flow<List<CategoryEntity>> = flowOf(categories)
        override fun getCategoryById(categoryId: Long): Flow<CategoryEntity?> = flowOf(categories.find { it.categoryId == categoryId })
        override suspend fun updateCategory(category: CategoryEntity) {}
        override fun getCategoriesWithProjects(): Flow<List<CategoryWithProjects>> = flowOf(emptyList())
        override fun getCategoriesWithProjectsAndTasks(): Flow<List<CategoryWithProjectsAndTasks>> = flowOf(emptyList())
        override suspend fun getOrCreateCategoryByName(name: String): Long {
            val existing = categories.find { it.name == name }
            if (existing != null) return existing.categoryId
            val newCat = CategoryEntity(categoryId = (categories.size + 1).toLong(), name = name)
            categories.add(newCat)
            return newCat.categoryId
        }

        override suspend fun upsertProject(project: ProjectEntity): Long {
            lastUpsertedProject = project
            val id = (projects.size + 1).toLong()
            val saved = project.copy(projectId = id)
            projects.add(saved)
            return id
        }
        override suspend fun deleteProject(project: ProjectEntity) { projects.remove(project) }
        override suspend fun deleteProjectById(projectId: Long) { projects.removeIf { it.projectId == projectId } }
        override fun getProjectById(projectId: Long): Flow<ProjectEntity?> = flowOf(projects.find { it.projectId == projectId })
        override suspend fun getProjectByNameAndCategory(categoryId: Long, name: String): ProjectEntity? {
            return projects.find { it.categoryId == categoryId && it.name == name }
        }
        override fun getAllProjects(): Flow<List<ProjectEntity>> = flowOf(projects)
        override fun getProjectsForCategory(categoryId: Long): Flow<List<ProjectEntity>> = flowOf(projects.filter { it.categoryId == categoryId })
        override suspend fun updateProject(project: ProjectEntity) {
            lastUpdatedProject = project
            val idx = projects.indexOfFirst { it.projectId == project.projectId }
            if (idx >= 0) projects[idx] = project
        }
        override suspend fun updateProjectUrgency(projectId: Long, isUrgent: Boolean) {}
        override suspend fun updateProjectFavorite(projectId: Long, isFavorite: Boolean) {}
        override fun searchProjects(searchQuery: String): Flow<List<ProjectEntity>> = flowOf(emptyList())
        override fun searchProjectsWithDetails(searchQuery: String): Flow<List<ProjectDetails>> = flowOf(emptyList())
        override fun getProjectsWithMatchingTasks(searchQuery: String): Flow<List<ProjectDetails>> = flowOf(emptyList())

        override suspend fun upsertTask(task: TaskEntity): Long {
            tasks.add(task)
            return tasks.size.toLong()
        }
        override suspend fun updateTask(task: TaskEntity) {}
        override suspend fun deleteTask(task: TaskEntity) { tasks.remove(task) }
        override fun getTasksForProject(projectId: Long): Flow<List<TaskEntity>> = flowOf(tasks.filter { it.projectId == projectId })
        override suspend fun getTaskById(taskId: Long): TaskEntity? = tasks.find { it.taskId == taskId }
        override suspend fun getTaskBySyncId(globalSyncId: String): TaskEntity? = tasks.find { it.globalSyncId == globalSyncId }
        override suspend fun updateTaskStatusBySyncId(globalSyncId: String, isChecked: Boolean, lastModified: Long) {}

        override suspend fun upsertPhoto(photo: PhotoEntity): Long {
            photos.add(photo)
            return photos.size.toLong()
        }
        override suspend fun deletePhoto(photo: PhotoEntity) { photos.remove(photo) }
        override fun getPhotosForProject(projectId: Long): Flow<List<PhotoEntity>> = flowOf(photos.filter { it.projectId == projectId })
        override fun getAllPhotos(): Flow<List<PhotoEntity>> = flowOf(photos)

        override suspend fun upsertExpense(expense: ExpenseEntity): Long = 0L
        override suspend fun deleteExpense(expense: ExpenseEntity) {}
        override suspend fun updateExpense(expense: ExpenseEntity) {}
        override fun getExpensesForProject(projectId: Long): Flow<List<ExpenseEntity>> = flowOf(emptyList())

        override fun getProjectWithPhotos(projectId: Long): Flow<ProjectWithPhotos?> = flowOf(null)
        override fun getProjectDetails(projectId: Long): Flow<ProjectDetails?> = flowOf(null)
        override fun getAllProjectDetails(): Flow<List<ProjectDetails>> = flowOf(emptyList())

        override suspend fun clearAllData() {}
    }

    @Test
    fun saveTaskClampsNegativeBudgetAndCreatesProjectWithZeroBudget() {
        runBlocking {
            val repo = FakePhotoDoRepo()
            val viewModel = SavePhotoViewModel(repo, AddPhotoToTaskUseCase(repo))

            viewModel.onEvent(SavePhotoEvent.OnProjectNameChanged("Test Project"))
            viewModel.onEvent(SavePhotoEvent.OnBudgetInputChanged("-50.0"))
            viewModel.saveTask()

            val upserted = repo.lastUpsertedProject!!
            assertNotNull(upserted)
            assertEquals(0.0, upserted.projectBudget, 0.001)
        }
    }

    @Test
    fun saveTaskMergingIntoExistingProjectWithNegativeBudgetInputNeverShrinksProjectBudget() {
        runBlocking {
            val repo = FakePhotoDoRepo()
            val existing = ProjectEntity(projectId = 10L, categoryId = 1L, name = "Test Project", projectBudget = 100.0)
            repo.categories.add(CategoryEntity(categoryId = 1L, name = "Uncategorized"))
            repo.projects.add(existing)

            val viewModel = SavePhotoViewModel(repo, AddPhotoToTaskUseCase(repo))

            viewModel.onEvent(SavePhotoEvent.OnProjectNameChanged("Test Project"))
            viewModel.onEvent(SavePhotoEvent.OnBudgetInputChanged("-50.0"))
            viewModel.saveTask()

            val updated = repo.lastUpdatedProject!!
            assertNotNull(updated)
            assertEquals(100.0, updated.projectBudget, 0.001)
        }
    }
}
