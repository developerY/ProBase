package com.zoewave.probase.gotmind.data.repository

import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnPreferencesRepositoryTest {

    @Test
    fun `test Learn Preferences Repository Unit Tests - initial state defaults`() {
        val state = LearnUserLearningState()
        assertTrue(state.bookmarkedLessonIds.isNotEmpty())
        assertTrue(state.completedLessonIds.isNotEmpty())
        assertEquals(24, state.totalCompletedCount)
    }
}
