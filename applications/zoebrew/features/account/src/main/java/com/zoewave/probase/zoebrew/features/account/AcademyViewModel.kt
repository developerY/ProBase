package com.zoewave.probase.zoebrew.features.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.zoewave.probase.zoebrew.model.AcademyLesson

data class AcademyUiState(
    /** Null shows the lesson list. */
    val selectedLessonId: String? = null,
    val lessons: List<AcademyLesson> = emptyList(),
    val completedIds: Set<String> = emptySet(),
    val bookmarkedIds: Set<String> = emptySet()
)

sealed interface AcademyEvent {
    data class ToggleCompleted(val lessonId: String) : AcademyEvent
    data class ToggleBookmark(val lessonId: String) : AcademyEvent
}

@HiltViewModel
class AcademyViewModel @Inject constructor(
    catalog: ZoeBrewCatalogSyncRepository,
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {
    val uiState = combine(
        catalog.academyLessonsFlow,
        ordering.completedAcademyLessonIdsFlow,
        ordering.bookmarkedAcademyLessonIdsFlow
    ) { lessons, completed, bookmarked ->
        AcademyUiState(lessons = lessons, completedIds = completed, bookmarkedIds = bookmarked)
    }.stateIn(viewModelScope, SharingStarted.Lazily, AcademyUiState())

    private fun toggleCompleted(lessonId: String) = save(lessonId, flipCompleted = true)
    private fun toggleBookmark(lessonId: String) = save(lessonId, flipBookmark = true)

    private fun save(lessonId: String, flipCompleted: Boolean = false, flipBookmark: Boolean = false) {
        val state = uiState.value
        viewModelScope.launch {
            ordering.toggleAcademyLessonCompleted(
                lessonId = lessonId,
                completed = (lessonId in state.completedIds) != flipCompleted,
                bookmarked = (lessonId in state.bookmarkedIds) != flipBookmark
            )
        }
    }

    fun onEvent(event: AcademyEvent) {
        when (event) {
            is AcademyEvent.ToggleCompleted -> toggleCompleted(event.lessonId)
            is AcademyEvent.ToggleBookmark -> toggleBookmark(event.lessonId)
        }
    }
}
