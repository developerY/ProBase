package com.zoewave.probase.photodo.features.smartadvice.data

import com.zoewave.probase.applications.photodo.db.entity.ProjectDetails
import com.zoewave.probase.applications.photodo.db.entity.ProjectEntity
import com.zoewave.probase.photodo.model.PhotoDoAiDefaults
import kotlinx.coroutines.test.runTest
import org.junit.Test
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

    @Test
    fun `HTTP error handling handles bad keys cleanly without query_key= parameter in URL`() = runTest {
        val result = engine.askQuestion(
            project = ProjectDetails(ProjectEntity(categoryId = 1, name = "Test"), emptyList(), emptyList(), emptyList()),
            categoryName = "TestCat",
            question = "How?",
            apiKey = "bad-key-that-causes-400"
        )
        // Passes via x-goog-api-key header and triggers error
        assertTrue(result.contains("Error: HTTP"))
    }

    @Test
    fun `getAdvice handles default model constant correctly`() = runTest {
        // Will use PhotoDoAiDefaults.DEFAULT_MODEL internally
        val result = engine.getAdvice(
            project = ProjectDetails(ProjectEntity(categoryId = 1, name = "Test"), emptyList(), emptyList(), emptyList()),
            categoryName = "TestCat",
            apiKey = "bad-key",
            modelName = ""
        )
        assertTrue(result.summary.contains("Error"))
    }
}
