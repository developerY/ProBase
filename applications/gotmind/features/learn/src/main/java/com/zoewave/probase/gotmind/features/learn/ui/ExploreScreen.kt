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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import androidx.compose.ui.graphics.vector.ImageVector
import com.zoewave.probase.gotmind.features.learn.R
import com.zoewave.probase.gotmind.model.learn.LearnContainerTone
import com.zoewave.probase.gotmind.data.catalog.LearnCatalog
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
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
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

        items(LearnCatalog.subjects, key = { it.id }) { subject ->
            SubjectLibraryCard(
                subject = subject,
                onClick = { onOpenLearnLesson(subject.defaultLessonId) },
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }
    }
}

@Composable
private fun SubjectLibraryCard(
    subject: LearnSubjectCategory,
    onClick: () -> Unit,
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

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("subject_card_${subject.id}"),
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLowest
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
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
    }
}
