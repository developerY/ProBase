package com.zoewave.probase.gotmind.model.learn

import androidx.annotation.DrawableRes
import kotlinx.serialization.Serializable

@Serializable
enum class GotMindPillar {
    GAMES,
    LEARN,
    ZEN
}

@Serializable
data class LearnLessonPoint(
    val number: Int,
    val title: String,
    val body: String
)

@Serializable
data class LearnQuizChoice(
    val label: String,
    val isCorrect: Boolean
)

@Serializable
data class LearnKnowledgeCheck(
    val question: String,
    val choices: List<LearnQuizChoice>,
    val explanation: String
)

@Serializable
data class LearnLesson(
    val id: String,
    val subjectId: String,
    val categoryLabel: String,
    val title: String,
    val hook: String,
    val readMinutes: Int,
    @DrawableRes val imageRes: Int = 0,
    val imageContentDescription: String,
    val points: List<LearnLessonPoint>,
    val knowledgeCheck: LearnKnowledgeCheck,
    val zenConnectionTitle: String = "Listen to Ocean Waves",
    val zenSoundscapeId: String = "ocean_waves"
)

@Serializable
enum class LearnContainerTone {
    SURFACE_VARIANT_PRIMARY,
    SECONDARY_CONTAINER,
    SURFACE_CONTAINER_PRIMARY,
    SURFACE_CONTAINER_SECONDARY
}

@Serializable
data class LearnSubjectCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconType: String = "science",
    val containerTone: LearnContainerTone,
    val defaultLessonId: String
)

@Serializable
data class LearnPath(
    val id: String,
    val title: String,
    val subtitle: String,
    val totalLessons: Int,
    val lessonTitles: List<String>,
    val lessonIds: List<String>,
    @DrawableRes val imageRes: Int? = null,
    val isFeatured: Boolean = false
)

@Serializable
data class LearnVocabularyWord(
    val id: String,
    val word: String,
    val pronunciation: String,
    val partOfSpeech: String,
    val definition: String,
    val origin: String
)

@Serializable
data class LearnSoundscape(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationLabel: String,
    val baseFrequencyHz: Double,
    val modulationHz: Double
)

@Serializable
data class LearnQuickQuizQuestion(
    val id: String,
    val category: String,
    val prompt: String,
    val choices: List<LearnQuizChoice>,
    val explanation: String
)

@Serializable
data class LearnUserLearningState(
    val bookmarkedLessonIds: Set<String> = setOf("ocean_tides", "japanese_chado"),
    val completedLessonIds: Set<String> = setOf("solar_system", "stars_born"),
    val savedWordIds: Set<String> = setOf("petrichor", "komorebi"),
    val selectedInterests: Set<String> = setOf("Science", "Nature", "History"),
    val offlineDownloadsEnabled: Boolean = true,
    val audioNarrationEnabled: Boolean = false
) {
    val totalCompletedCount: Int get() = 22 + completedLessonIds.size
    val totalVocabularyCount: Int get() = 14 + savedWordIds.size
}
