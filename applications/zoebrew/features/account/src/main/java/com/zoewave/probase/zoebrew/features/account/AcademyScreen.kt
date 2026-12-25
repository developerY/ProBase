package com.zoewave.probase.zoebrew.features.account

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.zoewave.probase.zoebrew.model.AcademyLesson

/** Shows the lesson list, or one lesson when [AcademyUiState.selectedLessonId] is set. */
@Composable
fun AcademyScreen(
    uiState: AcademyUiState,
    onEvent: (AcademyEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.selectedLessonId == null) {
        LessonList(uiState, navTo, modifier)
    } else {
        LessonDetail(uiState.selectedLessonId, uiState, onEvent, navTo, modifier)
    }
}

@Composable
private fun LessonList(
    uiState: AcademyUiState,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(title = "ZoeBrew Academy", onBackClick = { navTo(ZoeBrewRoute.Back) }) },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "progress") {
                val completed = uiState.lessons.count { it.lessonId in uiState.completedIds }
                Text("$completed of ${uiState.lessons.size} lessons completed", style = MaterialTheme.typography.bodyMedium)
            }
            items(uiState.lessons, key = { it.lessonId }) { lesson ->
                ZoeBrewCard(onClick = { navTo(ZoeBrewRoute.Academy(lesson.lessonId)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ZoeBrewBeverageImage(
                            imageUrl = lesson.imageUrl,
                            blurHash = lesson.blurHash,
                            artworkPaletteKey = lesson.artworkPaletteKey,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            cornerRadius = 12.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                listOfNotNull(
                                    lesson.durationLabel,
                                    "Completed".takeIf { lesson.lessonId in uiState.completedIds },
                                    "Bookmarked".takeIf { lesson.lessonId in uiState.bookmarkedIds }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = ZoeBrewPalette.MutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonDetail(
    lessonId: String,
    uiState: AcademyUiState,
    onEvent: (AcademyEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val lesson: AcademyLesson? = uiState.lessons.firstOrNull { it.lessonId == lessonId }
    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(title = "Academy Lesson", onBackClick = { navTo(ZoeBrewRoute.Back) }) },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        if (lesson == null) {
            ZoeBrewEmptyState(if (uiState.lessons.isEmpty()) "Loading…" else "This lesson isn't available.", Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ZoeBrewBeverageImage(
                imageUrl = lesson.imageUrl,
                blurHash = lesson.blurHash,
                artworkPaletteKey = lesson.artworkPaletteKey,
                contentDescription = lesson.title,
                modifier = Modifier.fillMaxWidth().height(200.dp),
                cornerRadius = 22.dp
            )
            Text(lesson.categoryTitle, style = MaterialTheme.typography.labelMedium, color = ZoeBrewPalette.Copper)
            Text(lesson.title, style = MaterialTheme.typography.headlineMedium)
            Text("${lesson.subtitle} · ${lesson.durationLabel}", style = MaterialTheme.typography.bodyMedium, color = ZoeBrewPalette.MutedText)
            LessonSection("Heritage", lesson.heritageSummary)
            LessonSection("The ZoeBrew Way", lesson.zoebrewInterpretation)
            LessonSection("Key Techniques", lesson.keyTechniques.joinToString("\n") { "• $it" })
            LessonSection("Pairs With", lesson.pairingSuggestion)
            lesson.linkedProductId?.let { ZoeBrewPrimaryButton("Order This Drink", { navTo(ZoeBrewRoute.CustomizeDrink(it)) }) }
            ZoeBrewOutlinedButton(if (lessonId in uiState.completedIds) "Mark as Not Completed" else "Mark as Completed", { onEvent(AcademyEvent.ToggleCompleted(lessonId)) })
            ZoeBrewOutlinedButton(if (lessonId in uiState.bookmarkedIds) "Remove Bookmark" else "Bookmark", { onEvent(AcademyEvent.ToggleBookmark(lessonId)) })
        }
    }
}

@Composable
private fun LessonSection(title: String, body: String) {
    if (body.isBlank()) return
    ZoeBrewCard {
        ZoeBrewSectionTitle(title)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}

// region Previews

private val previewState = ZoeBrewSeedCatalog.buildDefaultBundle().academyLessons.let { lessons ->
    AcademyUiState(
        lessons = lessons,
        completedIds = setOf(lessons.first().lessonId),
        bookmarkedIds = setOf(lessons.last().lessonId)
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun AcademyScreenPreview() {
    ZoeBrewTheme {
        AcademyScreen(uiState = previewState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun AcademyScreenLessonPreview() {
    ZoeBrewTheme {
        AcademyScreen(uiState = previewState.copy(selectedLessonId = previewState.lessons.first().lessonId), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LessonListPreview() {
    ZoeBrewTheme {
        LessonList(uiState = previewState, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LessonDetailMissingPreview() {
    ZoeBrewTheme {
        LessonDetail(lessonId = "missing", uiState = previewState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun LessonSectionPreview() {
    ZoeBrewPreviewSurface {
        LessonSection("Pairs With", "Almond croissant")
    }
}

// endregion
