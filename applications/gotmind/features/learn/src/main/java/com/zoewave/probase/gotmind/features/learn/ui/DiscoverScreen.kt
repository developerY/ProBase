package com.zoewave.probase.gotmind.features.learn.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoewave.probase.gotmind.features.learn.R
import com.zoewave.probase.gotmind.data.catalog.LearnCatalog
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState

@Composable
fun DiscoverScreen(
    userState: LearnUserLearningState,
    challengeSelectedIndex: Int?,
    onOpenLearnLesson: (String) -> Unit,
    onAnswerChallenge: (Int) -> Unit,
    onToggleSaveWord: (String) -> Unit,
    onNavigateToExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val dailyLearnLesson = LearnCatalog.getLessonById(LearnCatalog.dailyDiscoveryLessonId) ?: LearnCatalog.lessons.first()
    val wordOfDay = LearnCatalog.wordOfTheDay
    val isWordSaved = userState.savedWordIds.contains(wordOfDay.id)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Greeting Section
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.learn_discover_greeting),
                    style = MaterialTheme.typography.displaySmall,
                    color = colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.learn_discover_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        // Daily Discovery Featured Card
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.learn_daily_discovery_label),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                        color = colorScheme.primary
                    )
                    Text(
                        text = "${dailyLearnLesson.readMinutes + 1} min",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = { onOpenLearnLesson(dailyLearnLesson.id) })
                        .testTag("daily_discovery_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surfaceContainerLowest
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Image(
                            painter = painterResource(id = com.zoewave.probase.gotmind.features.learn.ui.components.getLearnLessonDrawableRes(dailyLearnLesson.id)),
                            contentDescription = dailyLearnLesson.imageContentDescription,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = dailyLearnLesson.categoryLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                color = colorScheme.secondary
                            )
                            Text(
                                text = dailyLearnLesson.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Why does the ocean rise and fall even when the weather is calm?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.learn_includes_knowledge_check),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Button(
                                onClick = { onOpenLearnLesson(dailyLearnLesson.id) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colorScheme.primary,
                                    contentColor = colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("read_lesson_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.learn_read_lesson),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Curiosity Challenge
        item {
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .testTag("curiosity_challenge_card"),
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.primary,
                contentColor = colorScheme.onPrimary
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colorScheme.primaryContainer)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.learn_curiosity_challenge),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                color = colorScheme.onPrimary
                            )
                        }
                        Text(
                            text = "2 min",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                            color = colorScheme.onPrimaryContainer
                        )
                    }

                    Text(
                        text = "Can humans hear sound in space?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onPrimary
                    )

                    val choices = listOf(
                        "Yes, if the sound is loud enough" to false,
                        "No, sound needs a medium to travel" to true
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        choices.forEachIndexed { index, (label, isCorrect) ->
                            val isSelected = challengeSelectedIndex == index
                            val bgColor = when {
                                isSelected && isCorrect -> colorScheme.surfaceContainerLowest
                                isSelected && !isCorrect -> colorScheme.secondaryContainer
                                else -> colorScheme.primaryContainer
                            }
                            val textColor = when {
                                isSelected && isCorrect -> colorScheme.primary
                                isSelected && !isCorrect -> colorScheme.onSecondaryContainer
                                else -> colorScheme.onPrimary
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        onAnswerChallenge(index)
                                    }
                                    .testTag("challenge_choice_$index"),
                                shape = CircleShape,
                                color = bgColor
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = textColor,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = challengeSelectedIndex != null,
                        enter = fadeIn() + expandVertically()
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("challenge_reveal_box"),
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLowest
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (challengeSelectedIndex == 1) {
                                        "Spot on — sound needs a medium"
                                    } else {
                                        "Good curiosity — sound needs a medium"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.primary
                                )
                                Text(
                                    text = "Sound travels as vibrations through air, water, or solids. In the near-vacuum of space, there are too few molecules to carry acoustic waves.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Word of the Day
        item {
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .testTag("word_of_the_day_card"),
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.learn_word_of_the_day),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                            color = colorScheme.secondary
                        )

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(role = Role.Button) { onToggleSaveWord(wordOfDay.id) }
                                .testTag("save_word_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colorScheme.surfaceContainerLowest)
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isWordSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isWordSaved) stringResource(R.string.learn_saved) else stringResource(R.string.learn_save),
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isWordSaved) stringResource(R.string.learn_saved) else stringResource(R.string.learn_save),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = wordOfDay.word,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "${wordOfDay.pronunciation} · ${wordOfDay.partOfSpeech}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    Text(
                        text = wordOfDay.definition,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Explore Knowledge Preview
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.learn_explore_knowledge),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onNavigateToExplore)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("all_subjects_link"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.learn_all_9_subjects),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onNavigateToExplore)
                            .testTag("quick_explore_science"),
                        shape = RoundedCornerShape(24.dp),
                        color = colorScheme.surfaceContainerLowest
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Science,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Science",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onNavigateToExplore)
                            .testTag("quick_explore_history"),
                        shape = RoundedCornerShape(24.dp),
                        color = colorScheme.surfaceContainerLowest
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                tint = colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "History",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
