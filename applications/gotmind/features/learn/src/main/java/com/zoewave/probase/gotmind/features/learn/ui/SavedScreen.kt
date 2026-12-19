package com.zoewave.probase.gotmind.features.learn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoewave.probase.gotmind.features.learn.R
import com.zoewave.probase.gotmind.data.catalog.LearnCatalog
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
    userState: LearnUserLearningState,
    onOpenLearnLesson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val bookmarkedLearnLessons = LearnCatalog.lessons.filter {
        userState.bookmarkedLessonIds.contains(it.id)
    }
    val savedWords = LearnCatalog.vocabularyWords.filter {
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
                            text = "$reviewCount saved concepts ready for a quick 1-minute refresh.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface
                        )
                    }

                    Button(
                        onClick = {
                            if (savedWords.isNotEmpty()) {
                                recallIndex = 0
                                recallRevealed = false
                                showRecallSheet = true
                            } else if (bookmarkedLearnLessons.isNotEmpty()) {
                                onOpenLearnLesson(bookmarkedLearnLessons.first().id)
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("review_button")
                    ) {
                        Text(
                            text = stringResource(R.string.learn_review),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Bookmarked LearnLessons
        item {
            Text(
                text = stringResource(R.string.learn_bookmarked_lessons),
                style = MaterialTheme.typography.headlineMedium,
                color = colorScheme.onSurface,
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
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surfaceContainerLowest
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Tap the bookmark icon inside any lesson to keep it here for offline reading.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(bookmarkedLearnLessons, key = { it.id }) { lesson ->
                Surface(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onOpenLearnLesson(lesson.id) }
                        .testTag("bookmarked_lesson_${lesson.id}"),
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surfaceContainerLowest
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = lesson.categoryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (lesson.id == "ocean_tides") colorScheme.secondary else colorScheme.primary
                            )
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${lesson.readMinutes} min",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Vocabulary Collection
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.learn_vocabulary_collection),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onSurface
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surfaceContainerLowest
                ) {
                    if (savedWords.isEmpty()) {
                        Text(
                            text = "Save the Word of the Day on Discover to grow your vocabulary collection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            savedWords.forEachIndexed { index, word ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Text(
                                            text = word.word,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = word.partOfSpeech,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = if (word.id == "petrichor") {
                                            "The earthy scent after rain falls on dry soil."
                                        } else {
                                            word.definition
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                if (index < savedWords.lastIndex) {
                                    HorizontalDivider(color = colorScheme.surfaceContainer)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecallSheet && savedWords.isNotEmpty()) {
        val currentWord = savedWords[recallIndex % savedWords.size]
        ModalBottomSheet(
            onDismissRequest = { showRecallSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.learn_gentle_recall),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                        color = colorScheme.primary
                    )
                    Text(
                        text = "${(recallIndex % savedWords.size) + 1} / ${savedWords.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = currentWord.word,
                            style = MaterialTheme.typography.displaySmall,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "${currentWord.pronunciation} · ${currentWord.partOfSpeech}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                            color = colorScheme.onSurfaceVariant
                        )
                        if (recallRevealed) {
                            Text(
                                text = currentWord.definition,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colorScheme.onSurface,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            Text(
                                text = currentWord.origin,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.secondary
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                Text(
                                    text = "Pause for a moment—can you recall what this word evokes?",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!recallRevealed) {
                        Button(
                            onClick = { recallRevealed = true },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Reveal meaning")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showRecallSheet = false },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Done")
                        }
                        Button(
                            onClick = {
                                recallIndex = (recallIndex + 1) % savedWords.size
                                recallRevealed = false
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Next card")
                        }
                    }
                }
            }
        }
    }
}
