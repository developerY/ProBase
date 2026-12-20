package com.zoewave.probase.gotmind.features.learn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.zoewave.probase.gotmind.model.GotMindRoute

enum class LearnTab(val label: String, val testTag: String) {
    DISCOVER("Discover", "learn_subtab_discover"),
    PATHS("Paths", "learn_subtab_paths"),
    EXPLORE("Explore", "learn_subtab_explore"),
    SAVED("Saved", "learn_subtab_saved"),
    MY_LEARNING("My Learning", "learn_subtab_my_learning")
}

@Composable
fun LearnScreen(
    modifier: Modifier = Modifier,
    viewModel: LearnViewModel = hiltViewModel(),
    navTo: (GotMindRoute) -> Unit = {}
) {
    val userState by viewModel.userState.collectAsState()
    val challengeSelectedIndex by viewModel.challengeSelectedIndex.collectAsState()
    var selectedTab by remember { mutableStateOf(LearnTab.DISCOVER) }

    val openLesson: (String) -> Unit = { lessonId ->
        navTo(GotMindRoute.LearnLessonDetail(lessonId))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sub-Tab Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LearnTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                Surface(
                    onClick = { selectedTab = tab },
                    shape = CircleShape,
                    color = if (isSelected) Color(0xFFD1FAE5) else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(tab.testTag)
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) Color(0xFF047857) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Selected Sub-Tab Content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (selectedTab) {
                LearnTab.DISCOVER -> {
                    DiscoverScreen(
                        userState = userState,
                        challengeSelectedIndex = challengeSelectedIndex,
                        onOpenLearnLesson = openLesson,
                        onAnswerChallenge = viewModel::answerCuriosityChallenge,
                        onToggleSaveWord = viewModel::toggleSavedWord,
                        onNavigateToExplore = { selectedTab = LearnTab.EXPLORE }
                    )
                }
                LearnTab.PATHS -> {
                    PathsScreen(
                        userState = userState,
                        onOpenLearnLesson = openLesson
                    )
                }
                LearnTab.EXPLORE -> {
                    ExploreScreen(
                        onOpenLearnLesson = openLesson
                    )
                }
                LearnTab.SAVED -> {
                    SavedScreen(
                        userState = userState,
                        onOpenLearnLesson = openLesson
                    )
                }
                LearnTab.MY_LEARNING -> {
                    MyLearningScreen(
                        userState = userState,
                        onToggleInterest = viewModel::toggleInterest,
                        onToggleOfflineDownloads = viewModel::setOfflineDownloads,
                        onToggleAudioNarration = viewModel::setAudioNarration
                    )
                }
            }
        }
    }
}
