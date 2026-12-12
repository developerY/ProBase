package com.zoewave.probase.photodo.mobile.financial

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.applications.photodo.db.entity.CategoryEntity
import com.zoewave.probase.applications.photodo.db.entity.CategoryWithProjectsAndTasks
import com.zoewave.probase.applications.photodo.db.entity.ProjectEntity
import com.zoewave.probase.applications.photodo.db.entity.ProjectWithTasks
import com.zoewave.probase.applications.photodo.db.repo.PhotoDoRepo
import com.zoewave.probase.photodo.mobile.core.financial.PhotoDoFinancialContextProvider
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.util.Locale

class PhotoDoFinancialContextProviderTest {

    private val repo: PhotoDoRepo = mockk()

    @Test
    fun `locale Germany produces EUR currency`() = runTest {
        val category = CategoryEntity(categoryId = 1, name = "Work")
        val project = ProjectEntity(projectId = 1, categoryId = 1, name = "Kitchen", projectBudget = 500.0, currentSpend = 100.0)
        val data = listOf(CategoryWithProjectsAndTasks(category, listOf(ProjectWithTasks(project, emptyList()))))
        every { repo.getCategoriesWithProjectsAndTasks() } returns flowOf(data)

        val provider = PhotoDoFinancialContextProvider(repo, localeProvider = { Locale.GERMANY })
        val jsonStr = provider.getFinancialContext()

        assertThat(jsonStr).contains("\"currency\":\"EUR\"")
    }

    @Test
    fun `countryless locale es falls back cleanly to USD without throwing`() = runTest {
        val category = CategoryEntity(categoryId = 1, name = "Work")
        val project = ProjectEntity(projectId = 1, categoryId = 1, name = "Kitchen", projectBudget = 500.0, currentSpend = 100.0)
        val data = listOf(CategoryWithProjectsAndTasks(category, listOf(ProjectWithTasks(project, emptyList()))))
        every { repo.getCategoriesWithProjectsAndTasks() } returns flowOf(data)

        val provider = PhotoDoFinancialContextProvider(repo, localeProvider = { Locale("es") })
        val jsonStr = provider.getFinancialContext()

        assertThat(jsonStr).contains("\"currency\":\"USD\"")
    }

    @Test
    fun `two projects both named Kitchen in different categories both appear in output with no key collision`() = runTest {
        val cat1 = CategoryEntity(categoryId = 1, name = "Work")
        val cat2 = CategoryEntity(categoryId = 2, name = "Home")
        val proj1 = ProjectEntity(projectId = 1, categoryId = 1, name = "Kitchen", projectBudget = 500.0, currentSpend = 100.0)
        val proj2 = ProjectEntity(projectId = 2, categoryId = 2, name = "Kitchen", projectBudget = 300.0, currentSpend = 50.0)

        val data = listOf(
            CategoryWithProjectsAndTasks(cat1, listOf(ProjectWithTasks(proj1, emptyList()))),
            CategoryWithProjectsAndTasks(cat2, listOf(ProjectWithTasks(proj2, emptyList())))
        )
        every { repo.getCategoriesWithProjectsAndTasks() } returns flowOf(data)

        val provider = PhotoDoFinancialContextProvider(repo, localeProvider = { Locale.US })
        val jsonStr = provider.getFinancialContext()!!

        assertThat(jsonStr).contains("\"1_kitchen\":400.0")
        assertThat(jsonStr).contains("\"2_kitchen\":250.0")
    }
}
