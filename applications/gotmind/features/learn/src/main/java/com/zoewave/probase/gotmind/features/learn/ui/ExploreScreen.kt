package com.zoewave.probase.gotmind.features.learn.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoewave.probase.gotmind.features.learn.R
import com.zoewave.probase.gotmind.data.catalog.LearnCatalog
import com.zoewave.probase.gotmind.model.learn.LearnContainerTone
import com.zoewave.probase.gotmind.model.learn.LearnSubjectCategory

val LearnSubjectCategory.icon: ImageVector
    get() = when (iconType) {
        "history" -> Icons.Outlined.AccountBalance
        "nature" -> Icons.Outlined.Eco
        "technology" -> Icons.Outlined.Memory
        "language" -> Icons.Outlined.Translate
        "culture" -> Icons.Outlined.Palette
        "math" -> Icons.Outlined.Calculate
        "philosophy" -> Icons.Outlined.Lightbulb
        "everyday" -> Icons.Outlined.HomeRepairService
        else -> Icons.Outlined.Science
    }

@Composable
fun ExploreScreen(
    onOpenLearnLesson: (String) -> Unit,
    challengeSelectedIndex: Int? = null,
    onAnswerChallenge: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.learn_explore_knowledge),
                    style = MaterialTheme.typography.displaySmall,
                    color = colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.learn_explore_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        // Interactive Curiosity Challenge (Moved to Explore Screen)
        item {
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .testTag("curiosity_challenge_card"),
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CURIOSITY CHALLENGE",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                            color = Color(0xFF059669)
                        )
                        Text(
                            text = "2 min",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "Can humans hear sound in space?",
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )

                    val choices = listOf(
                        "Yes, if the sound is loud enough" to false,
                        "No, sound needs a medium to travel" to true
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        choices.forEachIndexed { index, (label, isCorrect) ->
                            val isSelected = challengeSelectedIndex == index
                            val bgColor = when {
                                isSelected && isCorrect -> Color(0xFFD1FAE5)
                                isSelected && !isCorrect -> Color(0xFFFEE2E2)
                                else -> colorScheme.surfaceContainer
                            }
                            val textColor = when {
                                isSelected && isCorrect -> Color(0xFF047857)
                                isSelected && !isCorrect -> Color(0xFFB91C1C)
                                else -> colorScheme.onSurface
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
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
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
                            color = colorScheme.surfaceContainerLow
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
                                    color = Color(0xFF059669)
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

        // Subjects Section Header
        item {
            Text(
                text = "ALL SUBJECTS & LESSONS",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                color = Color(0xFF059669),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }

        items(LearnCatalog.subjects, key = { it.id }) { subject ->
            SubjectLibraryCard(
                subject = subject,
                onOpenLesson = onOpenLearnLesson,
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }
    }
}

@Composable
private fun SubjectLibraryCard(
    subject: LearnSubjectCategory,
    onOpenLesson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val (bgColor, iconTint) = when (subject.containerTone) {
        LearnContainerTone.SURFACE_VARIANT_PRIMARY ->
            colorScheme.surfaceVariant to colorScheme.primary
        LearnContainerTone.SECONDARY_CONTAINER ->
            colorScheme.secondaryContainer to colorScheme.onSecondaryContainer
        LearnContainerTone.SURFACE_CONTAINER_PRIMARY ->
            colorScheme.surfaceContainer to colorScheme.primary
        LearnContainerTone.SURFACE_CONTAINER_SECONDARY ->
            colorScheme.surfaceContainer to colorScheme.secondary
    }

    val subjectLessons = LearnCatalog.lessons.filter { it.subjectId == subject.id }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = { onOpenLesson(subject.defaultLessonId) })
            .testTag("subject_card_${subject.id}"),
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = subject.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = subject.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = subject.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            if (subjectLessons.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectLessons.forEach { lesson ->
                        Surface(
                            onClick = { onOpenLesson(lesson.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lesson.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${lesson.readMinutes + 1} min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF059669)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
