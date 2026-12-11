package com.zoewave.probase.photodo.features.smartadvice.data

import com.zoewave.probase.applications.photodo.db.entity.ProjectDetails
import com.zoewave.probase.applications.photodo.db.entity.ProjectEntity
import com.zoewave.probase.applications.photodo.db.entity.TaskEntity
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SmartAdviceEngineTest {

    private val engine = SmartAdviceEngine()

    @Test
    fun `getAdvice returns error if apiKey is blank`() = runTest {
        val result = engine.getAdvice(
            project = ProjectDetails(ProjectEntity(categoryId = 1, name = "Test"), emptyList(), emptyList(), emptyList()),
            categoryName = "TestCat",
            apiKey = ""
        )
        assertTrue(result.summary.contains("Error: API key is blank"))
    }

    @Test
    fun `askQuestion returns error if apiKey is blank`() = runTest {
        val result = engine.askQuestion(
            project = ProjectDetails(ProjectEntity(categoryId = 1, name = "Test"), emptyList(), emptyList(), emptyList()),
            categoryName = "TestCat",
            question = "How?",
            apiKey = ""
        )
        assertTrue(result.contains("Error: API key is blank"))
    }
}
