package com.zoewave.probase.gotmind.data.catalog

import org.junit.Assert.assertTrue
import org.junit.Test

class ZenCatalogTest {

    @Test
    fun meditationCategoriesArePopulated() {
        val categories = ZenCatalog.meditationCategories
        assertTrue("Categories should not be empty", categories.isNotEmpty())
        categories.forEach { category ->
            assertTrue("Category ${category.title} should have sessions", category.sessions.isNotEmpty())
        }
    }

    @Test
    fun soundscapesArePopulated() {
        val sounds = ZenCatalog.soundscapes
        assertTrue("Soundscapes should not be empty", sounds.isNotEmpty())
    }

    @Test
    fun mindfulnessExercisesArePopulated() {
        val exercises = ZenCatalog.mindfulnessExercises
        assertTrue("Mindfulness exercises should not be empty", exercises.isNotEmpty())
    }
}