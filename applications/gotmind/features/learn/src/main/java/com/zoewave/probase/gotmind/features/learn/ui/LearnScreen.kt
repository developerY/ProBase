package com.zoewave.probase.gotmind.features.learn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.zoewave.probase.gotmind.model.GotMindRoute

@Composable
fun LearnScreen(
    modifier: Modifier = Modifier,
    viewModel: LearnViewModel = hiltViewModel(),
    navTo: (GotMindRoute) -> Unit = {}
) {
    val userState by viewModel.userState.collectAsState()
    val dailyDiscoveryLesson by viewModel.dailyDiscoveryLesson.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val challengeSelectedIndex by viewModel.challengeSelectedIndex.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DiscoverScreen(
            userState = userState,
            dailyLearnLesson = dailyDiscoveryLesson,
            isSyncing = isSyncing,
            challengeSelectedIndex = challengeSelectedIndex,
            onOpenLearnLesson = { lessonId ->
                navTo(GotMindRoute.LearnLessonDetail(lessonId))
            },
            onAnswerChallenge = viewModel::answerCuriosityChallenge,
            onToggleSaveWord = viewModel::toggleSavedWord,
            onNavigateToExplore = { navTo(GotMindRoute.LearnExplore) },
            onOpenPaths = { navTo(GotMindRoute.LearnPaths) },
            onOpenSaved = { navTo(GotMindRoute.LearnSaved) },
            onOpenMyLearning = { navTo(GotMindRoute.LearnMyLearning) }
        )
    }
}
