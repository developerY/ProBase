package com.zoewave.probase.gotmind.data.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnCatalogTest {

    @Test
    fun `test Learn Catalog Unit Tests - catalog contents non empty`() {
        assertTrue(LearnCatalog.lessons.isNotEmpty())
        assertTrue(LearnCatalog.subjects.isNotEmpty())
        assertTrue(LearnCatalog.learningPaths.isNotEmpty())
        assertTrue(LearnCatalog.vocabularyWords.isNotEmpty())
    }

    @Test
    fun `test Learn Catalog Unit Tests - lesson by id lookup`() {
        val lesson = LearnCatalog.getLessonById("ocean_tides")
        assertNotNull(lesson)
        assertEquals("Why Does the Ocean Have Tides?", lesson?.title)
    }

    @Test
    fun `test Learn Catalog Unit Tests - lessons have unique ids`() {
        val ids = LearnCatalog.lessons.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }
}
