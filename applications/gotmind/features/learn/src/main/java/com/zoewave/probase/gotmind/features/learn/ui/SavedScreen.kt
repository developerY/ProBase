package com.zoewave.probase.gotmind.features.learn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoewave.probase.gotmind.features.learn.R
import com.zoewave.probase.gotmind.model.learn.LearnLesson
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState
import com.zoewave.probase.gotmind.model.learn.LearnVocabularyWord

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
    userState: LearnUserLearningState,
    onOpenLearnLesson: (String) -> Unit,
    modifier: Modifier = Modifier,
    lessons: List<LearnLesson> = emptyList(),
    vocabularyWords: List<LearnVocabularyWord> = emptyList(),
    wordOfDay: LearnVocabularyWord? = null,
    onToggleSaveWord: (String) -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    val activeWordOfDay = wordOfDay ?: vocabularyWords.firstOrNull()
    val isWordSaved = activeWordOfDay != null && userState.savedWordIds.contains(activeWordOfDay.id)
    val bookmarkedLearnLessons = lessons.filter {
        userState.bookmarkedLessonIds.contains(it.id)
    }
    val savedWords = vocabularyWords.filter {
        userState.savedWordIds.contains(it.id)
    }

    var showRecallSheet by remember { mutableStateOf(false) }
    var recallIndex by remember { mutableIntStateOf(0) }
    var recallRevealed by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.learn_saved_library),
                    style = MaterialTheme.typography.displaySmall,
                    color = colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.learn_saved_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        // Word of the Day Card (CDN-driven)
        if (activeWordOfDay != null) {
            item {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .testTag("word_of_the_day_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surfaceContainerLowest
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WORD OF THE DAY",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                                color = Color(0xFF059669)
                            )

                            Surface(
                                onClick = { onToggleSaveWord(activeWordOfDay.id) },
                                shape = CircleShape,
                                color = colorScheme.surfaceContainerLow,
                                modifier = Modifier.testTag("save_word_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isWordSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = if (isWordSaved) "Saved" else "Save",
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isWordSaved) "Saved" else "Save",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF059669)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = activeWordOfDay.word,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "${activeWordOfDay.pronunciation} · ${activeWordOfDay.partOfSpeech}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        Text(
                            text = activeWordOfDay.definition,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Gentle Recall Card
        item {
            val reviewCount = (bookmarkedLearnLessons.size).coerceAtLeast(savedWords.size).coerceAtLeast(0)
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .testTag("gentle_recall_card"),
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.learn_gentle_recall),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                            color = colorScheme.primary
                        )
                        Text(
                            text = if (savedWords.isNotEmpty()) {
                                "Review ${savedWords.size} saved vocabulary word${if (savedWords.size > 1) "s" else ""}"
                            } else {
                                "Review saved lessons and vocabulary words"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            if (savedWords.isNotEmpty()) {
                                recallIndex = 0
                                recallRevealed = false
                                showRecallSheet = true
                            }
                        },
                        enabled = savedWords.isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("start_recall_button")
                    ) {
                        Text(
                            text = stringResource(R.string.learn_review),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Saved Lessons Header
        item {
            Text(
                text = "BOOKMARKED LESSONS",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                color = Color(0xFF059669),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            )
        }

        if (bookmarkedLearnLessons.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLowest
                ) {
                    Text(
                        text = "No bookmarked lessons yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(bookmarkedLearnLessons, key = { it.id }) { lesson ->
                Surface(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = { onOpenLearnLesson(lesson.id) })
                        .testTag("bookmarked_lesson_${lesson.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLowest
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = lesson.categoryLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = colorScheme.secondary
                        )
                        Text(
                            text = lesson.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Saved Words Section
        item {
            Text(
                text = "SAVED VOCABULARY",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                color = Color(0xFF059669),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
        }

        if (savedWords.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLowest
                ) {
                    Text(
                        text = "No saved vocabulary words yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(savedWords, key = { it.id }) { word ->
                Surface(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .testTag("saved_word_${word.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLowest
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = word.word,
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "${word.pronunciation} · ${word.partOfSpeech}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = word.definition,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = word.origin,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.secondary
                        )
                    }
                }
            }
        }
    }

    if (showRecallSheet && savedWords.isNotEmpty()) {
        val currentWord = savedWords.getOrNull(recallIndex) ?: savedWords.first()
        ModalBottomSheet(
            onDismissRequest = { showRecallSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "RECALL PRACTICE",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                    color = colorScheme.primary
                )

                Text(
                    text = currentWord.word,
                    style = MaterialTheme.typography.displaySmall,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "${currentWord.pronunciation} · ${currentWord.partOfSpeech}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )

                if (!recallRevealed) {
                    Button(
                        onClick = { recallRevealed = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text("Reveal Definition")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = currentWord.definition,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = currentWord.origin,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.secondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (recallIndex + 1 < savedWords.size) {
                                    recallIndex += 1
                                    recallRevealed = false
                                } else {
                                    showRecallSheet = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = CircleShape
                        ) {
                            Text(if (recallIndex + 1 < savedWords.size) "Next Word" else "Done")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
