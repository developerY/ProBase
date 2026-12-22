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
    val remoteImageUrl: String = "",
    val imageContentDescription: String,
    val points: List<LearnLessonPoint>,
    val knowledgeCheck: LearnKnowledgeCheck,
    val zenConnectionTitle: String = "Listen to Ocean Waves",
    val zenSoundscapeId: String = "ocean_waves",
    val sortOrder: Int = 0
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
    val defaultLessonId: String,
    val sortOrder: Int = 0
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
    val remoteImageUrl: String = "",
    val isFeatured: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
data class LearnVocabularyWord(
    val id: String,
    val word: String,
    val pronunciation: String,
    val partOfSpeech: String,
    val definition: String,
    val origin: String,
    val publishDate: String = "",
    val exampleSentence: String = ""
)

@Serializable
data class LearnDailyWord(
    val id: String,
    val publishDate: String,
    val word: String,
    val pronunciation: String,
    val partOfSpeech: String,
    val definition: String,
    val exampleSentence: String = "",
    val origin: String
) {
    fun toVocabularyWord(): LearnVocabularyWord = LearnVocabularyWord(
        id = id,
        word = word,
        pronunciation = pronunciation,
        partOfSpeech = partOfSpeech,
        definition = definition,
        origin = origin,
        publishDate = publishDate,
        exampleSentence = exampleSentence
    )
}

@Serializable
data class LearnCrosswordClue(
    val number: Int,
    val row: Int,
    val col: Int,
    val length: Int,
    val clue: String
)

@Serializable
data class LearnCrosswordClues(
    val across: List<LearnCrosswordClue>,
    val down: List<LearnCrosswordClue>
)

@Serializable
data class LearnCrossword(
    val id: String,
    val title: String,
    val difficulty: String,
    val publishDate: String,
    val width: Int,
    val height: Int,
    val solutionGrid: List<String>,
    val clues: LearnCrosswordClues
)

@Serializable
data class LearnRemoteSubject(
    val id: String,
    val sortOrder: Int = 0,
    val title: String,
    val subtitle: String,
    val iconType: String = "science",
    val containerTone: String = "SURFACE_VARIANT_PRIMARY",
    val defaultLessonId: String
)

@Serializable
data class LearnRemotePath(
    val id: String,
    val sortOrder: Int = 0,
    val title: String,
    val subtitle: String,
    val totalLessons: Int,
    val lessonTitles: List<String>,
    val lessonIds: List<String>,
    val imagePath: String = "",
    val isFeatured: Boolean = false
)

@Serializable
data class LearnRemoteLesson(
    val id: String,
    val sortOrder: Int = 0,
    val subjectId: String,
    val categoryLabel: String,
    val title: String,
    val hook: String,
    val readMinutes: Int,
    val imagePath: String = "",
    val imageContentDescription: String,
    val points: List<LearnLessonPoint>,
    val knowledgeCheck: LearnKnowledgeCheck,
    val zenConnectionTitle: String = "Listen to Ocean Waves",
    val zenSoundscapeId: String = "ocean_waves"
)

@Serializable
data class LearnCanonicalBundle(
    val schemaVersion: Int = 1,
    val bundleVersion: Int,
    val generatedAt: String,
    val dailyDiscoveryLessonId: String,
    val allInterests: List<String> = emptyList(),
    val subjects: List<LearnRemoteSubject>,
    val paths: List<LearnRemotePath>,
    val lessons: List<LearnRemoteLesson>,
    val dailyWords: List<LearnDailyWord>,
    val crosswords: List<LearnCrossword>
)

@Serializable
data class LearnBundleManifest(
    val schemaVersion: Int,
    val bundleVersion: Int,
    val keyId: String,
    val bundlePath: String,
    val sha256: String,
    val signature: String,
    val uncompressedBytes: Long,
    val compressedBytes: Long,
    val generatedAt: String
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
