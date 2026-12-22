package com.zoewave.probase.gotmind.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "learn_subjects")
data class LearnSubjectEntity(
    @PrimaryKey val id: String,
    val sortOrder: Int,
    val title: String,
    val subtitle: String,
    val iconType: String,
    val containerTone: String,
    val defaultLessonId: String
)

@Entity(tableName = "learn_paths")
data class LearnPathEntity(
    @PrimaryKey val id: String,
    val sortOrder: Int,
    val title: String,
    val subtitle: String,
    val totalLessons: Int,
    val lessonTitlesJson: String,
    val lessonIdsJson: String,
    val remoteImageUrl: String,
    val isFeatured: Boolean
)

@Entity(tableName = "learn_lessons")
data class LearnLessonEntity(
    @PrimaryKey val id: String,
    val sortOrder: Int,
    val subjectId: String,
    val categoryLabel: String,
    val title: String,
    val hook: String,
    val readMinutes: Int,
    val remoteImageUrl: String,
    val imageContentDescription: String,
    val pointsJson: String,
    val knowledgeCheckJson: String,
    val zenConnectionTitle: String,
    val zenSoundscapeId: String
)

@Entity(tableName = "learn_daily_words")
data class LearnDailyWordEntity(
    @PrimaryKey val id: String,
    val publishDate: String,
    val word: String,
    val pronunciation: String,
    val partOfSpeech: String,
    val definition: String,
    val exampleSentence: String,
    val origin: String
)

@Entity(tableName = "learn_crosswords")
data class LearnCrosswordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val difficulty: String,
    val publishDate: String,
    val width: Int,
    val height: Int,
    val solutionGridJson: String,
    val cluesJson: String
)
