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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoewave.probase.gotmind.features.learn.R
import com.zoewave.probase.gotmind.features.learn.ui.components.LearnCdnArtwork
import com.zoewave.probase.gotmind.model.learn.LearnPath
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PathsScreen(
    userState: LearnUserLearningState,
    paths: List<LearnPath> = emptyList(),
    onOpenLearnLesson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    if (paths.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val featuredPath = paths.firstOrNull { it.isFeatured } ?: paths.first()
    val otherPaths = paths.filterNot { it.id == featuredPath.id }
    var selectedPathSheet by remember { mutableStateOf<LearnPath?>(null) }

    val universeCompletedCount = featuredPath.lessonIds
        .take(featuredPath.totalLessons)
        .withIndex()
        .count { (idx, id) -> idx < 2 || userState.completedLessonIds.contains(id) }
        .coerceAtMost(featuredPath.totalLessons)

    val nextIndex = featuredPath.lessonIds.indexOfFirst { !userState.completedLessonIds.contains(it) }
        .takeIf { it >= 0 } ?: 0
    val nextTitle = featuredPath.lessonTitles.getOrElse(nextIndex) { featuredPath.title }
    val nextLearnLessonId = featuredPath.lessonIds.getOrElse(nextIndex) { "ocean_tides" }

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
                    text = stringResource(R.string.learn_learning_paths),
                    style = MaterialTheme.typography.displaySmall,
                    color = colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.learn_paths_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        // Featured Path Card
        item {
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { selectedPathSheet = featuredPath }
                    .testTag("featured_path_card"),
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LearnCdnArtwork(
                        imageUrl = featuredPath.remoteImageUrl,
                        contentDescription = featuredPath.title,
                        fallbackIcon = Icons.Outlined.Route,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.learn_featured_path),
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                                color = colorScheme.primary
                            )
                            Text(
                                text = "$universeCompletedCount / ${featuredPath.totalLessons} lessons",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = featuredPath.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = featuredPath.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { onOpenLearnLesson(nextLearnLessonId) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("continue_path_button")
                    ) {
                        Text(
                            text = "Continue: $nextTitle",
                            style = MaterialTheme.typography.labelLarge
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

        // More Journeys Header + Cards
        if (otherPaths.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.learn_more_journeys),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        otherPaths.forEach { path ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { selectedPathSheet = path }
                                    .testTag("path_card_${path.id}"),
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
                                            text = path.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = path.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${path.totalLessons} lessons",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                        color = colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPathSheet?.let { path ->
        ModalBottomSheet(
            onDismissRequest = { selectedPathSheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = path.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "Jump to any lesson in this journey.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
                path.lessonTitles.forEachIndexed { idx, title ->
                    val lessonId = path.lessonIds.getOrElse(idx) { "ocean_tides" }
                    val done = userState.completedLessonIds.contains(lessonId)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedPathSheet = null
                                onOpenLearnLesson(lessonId)
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (done) colorScheme.primary else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "${idx + 1}. $title",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
