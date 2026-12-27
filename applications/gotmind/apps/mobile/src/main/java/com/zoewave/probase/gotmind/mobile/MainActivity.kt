package com.zoewave.probase.gotmind.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.zoewave.probase.gotmind.features.calm.ui.CalmBreathingScreen
import com.zoewave.probase.gotmind.features.calm.ui.CalmGuidedMeditationScreen
import com.zoewave.probase.gotmind.features.calm.ui.CalmMindfulnessScreen
import com.zoewave.probase.gotmind.features.calm.ui.CalmProgressScreen
import com.zoewave.probase.gotmind.features.calm.ui.CalmQuietTimeScreen
import com.zoewave.probase.gotmind.features.calm.ui.CalmSharedViewModel
import com.zoewave.probase.gotmind.features.calm.ui.CalmSoundscapesScreen
import com.zoewave.probase.gotmind.features.tea.ui.SeasonalRitualsScreen
import com.zoewave.probase.gotmind.features.tea.ui.TeaCeremonyScreen
import com.zoewave.probase.gotmind.features.tea.ui.TeaRitualSessionScreen
import com.zoewave.probase.gotmind.features.tea.ui.TeaUtensilsGuideScreen
import com.zoewave.probase.gotmind.features.tea.ui.TeaViewModel
import com.zoewave.probase.gotmind.features.games.GamesScreen
import com.zoewave.probase.gotmind.features.leaderboard.ui.LeaderboardScreen
import com.zoewave.probase.gotmind.features.memblox.MemBloxEvent
import com.zoewave.probase.gotmind.features.memblox.MemBloxViewModel
import com.zoewave.probase.gotmind.features.memblox.ui.MemBloxScreen
import com.zoewave.probase.gotmind.features.mindwave.MindWaveEvent
import com.zoewave.probase.gotmind.features.mindwave.MindWaveViewModel
import com.zoewave.probase.gotmind.features.mindwave.ui.MindWaveScreen
import com.zoewave.probase.gotmind.features.settings.ui.GamesSettingsScreen
import com.zoewave.probase.gotmind.features.settings.ui.LearnSettingsScreen
import com.zoewave.probase.gotmind.features.settings.ui.SettingsScreen
import com.zoewave.probase.gotmind.features.settings.ui.SettingsViewModel
import com.zoewave.probase.gotmind.features.settings.ui.ZenSettingsScreen
import com.zoewave.probase.gotmind.mobile.ui.GameViewModel
import com.zoewave.probase.gotmind.mobile.ui.components.GameScreen
import com.zoewave.probase.gotmind.mobile.ui.components.GotMindFrontPageScreen
import com.zoewave.probase.gotmind.features.learn.ui.LearnScreen
import com.zoewave.probase.gotmind.features.learn.ui.LearnLessonDetailScreen
import com.zoewave.probase.gotmind.features.learn.ui.LearnViewModel
import com.zoewave.probase.gotmind.mobile.ui.theme.GotMindTheme
import com.zoewave.probase.gotmind.model.GotMindRoute
import com.zoewave.probase.gotmind.model.TopLevelDestination
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.serialization.json.Json

/** Keeps the user on their current screen across rotation, theme changes and process death. */
private val BackStackSaver = listSaver<SnapshotStateList<GotMindRoute>, String>(
    save = { stack -> stack.map { Json.encodeToString(GotMindRoute.serializer(), it) } },
    restore = { saved ->
        saved.map { Json.decodeFromString(GotMindRoute.serializer(), it) }.toMutableStateList()
    }
)

/** Runs [action] once per navigation entry; it is not repeated after rotation. */
@Composable
private fun StartOnce(action: () -> Unit) {
    var started by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!started) {
            started = true
            action()
        }
    }
}

val topLevelDestinations = listOf(
    TopLevelDestination(GotMindRoute.Games, Icons.Default.Games, R.string.nav_games),
    TopLevelDestination(GotMindRoute.Learn, Icons.Default.MenuBook, R.string.nav_learn),
    TopLevelDestination(GotMindRoute.Calm, Icons.Default.SelfImprovement, R.string.nav_calm)
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsVm: SettingsViewModel = hiltViewModel()
            val themeSettings by settingsVm.themeSettings.collectAsState()
            val gameSettings by settingsVm.gameSettings.collectAsState()
            val firebaseId by settingsVm.firebaseId.collectAsState()

            GotMindTheme(
                appTheme = themeSettings.theme,
                palette = themeSettings.palette
            ) {
                val backStack = rememberSaveable(saver = BackStackSaver) {
                    mutableStateListOf<GotMindRoute>(GotMindRoute.Home)
                }
                val currentRoute = backStack.lastOrNull() ?: GotMindRoute.Home
                val mainPages = setOf(GotMindRoute.Home, GotMindRoute.Games, GotMindRoute.Learn, GotMindRoute.Calm)
                val pillarPages = setOf(GotMindRoute.Games, GotMindRoute.Learn, GotMindRoute.Calm)
                val shouldShowBottomBar = currentRoute in mainPages

                Scaffold(
                    topBar = {
                        if (currentRoute in pillarPages) {
                            TopAppBar(
                                title = {},
                                navigationIcon = {
                                    IconButton(
                                        onClick = {
                                            backStack.clear()
                                            backStack.add(GotMindRoute.Home)
                                        },
                                        modifier = Modifier.testTag("nav_home_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Home,
                                            contentDescription = stringResource(R.string.nav_home),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = {
                                            val settingsRoute = when (currentRoute) {
                                                GotMindRoute.Games -> GotMindRoute.GamesSettings
                                                GotMindRoute.Learn -> GotMindRoute.LearnSettings
                                                GotMindRoute.Calm -> GotMindRoute.ZenSettings
                                                else -> GotMindRoute.Settings
                                            }
                                            backStack.add(settingsRoute)
                                        },
                                        modifier = Modifier.testTag("nav_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = stringResource(R.string.nav_settings),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.Transparent
                                )
                            )
                        }
                    },
                    bottomBar = {
                        if (shouldShowBottomBar) {
                            GotMindBottomBar(
                                currentRoute = currentRoute,
                                onNavigate = { route ->
                                    if (route != currentRoute) {
                                        backStack.clear()
                                        backStack.add(route)
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        NavDisplay(
                            backStack = backStack,
                            modifier = Modifier.padding(innerPadding),
                            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                            entryDecorators = listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberViewModelStoreNavEntryDecorator()
                            ),
                            entryProvider = { route ->
                                val navigateTo: (GotMindRoute) -> Unit = { dest ->
                                    if (dest == GotMindRoute.Back) {
                                        if (backStack.size > 1) backStack.removeLastOrNull()
                                    } else {
                                        if (dest != route) {
                                            if (dest in topLevelDestinations.map { it.route } || dest == GotMindRoute.Home) {
                                                backStack.clear()
                                            }
                                            backStack.add(dest)
                                        }
                                    }
                                }

                                NavEntry(route) {
                                    when (route) {
                                        GotMindRoute.Home -> GotMindFrontPageScreen(
                                            onGamesClick = { navigateTo(GotMindRoute.Games) },
                                            onLearnClick = { navigateTo(GotMindRoute.Learn) },
                                            onZenClick = { navigateTo(GotMindRoute.Calm) },
                                            onSettingsClick = { navigateTo(GotMindRoute.Settings) }
                                        )
                                        GotMindRoute.Games -> GamesScreen(
                                            uiState = com.zoewave.probase.gotmind.features.games.GamesUiState,
                                            onEvent = {},
                                            navTo = navigateTo
                                        )
                                        GotMindRoute.Learn -> LearnScreen(
                                            navTo = navigateTo
                                        )
                                        GotMindRoute.Calm -> {
                                            val viewModel: CalmSharedViewModel = hiltViewModel()
                                            val mindIntention by viewModel.mindIntention.collectAsState()
                                            val mindPromptIndex by viewModel.mindPromptIndex.collectAsState()
                                            com.zoewave.probase.gotmind.features.calm.ui.CalmScreen(
                                                mode = com.zoewave.probase.gotmind.model.calm.GotMindMode.ZEN,
                                                mindIntention = mindIntention,
                                                mindPromptIndex = mindPromptIndex,
                                                onMindIntentionChange = viewModel::updateMindIntention,
                                                onCycleMindPrompt = viewModel::cycleMindPrompt,
                                                onSaveMindReflection = viewModel::saveMindReflection,
                                                onQuickBreathReset = { navigateTo(GotMindRoute.CalmQuickBreath) },
                                                onBeginMomentOfCalm = { navigateTo(GotMindRoute.CalmFeaturedMeditation) },
                                                onOpenBreathing = { navigateTo(GotMindRoute.CalmBreathing) },
                                                onOpenMeditations = { navigateTo(GotMindRoute.CalmGuidedMeditation) },
                                                onOpenSoundscapes = { navigateTo(GotMindRoute.CalmSoundscapes) },
                                                onOpenQuietTime = { navigateTo(GotMindRoute.CalmQuietTime) },
                                                onOpenMindfulness = { navigateTo(GotMindRoute.CalmMindfulness) },
                                                onZenTeaClick = { navigateTo(GotMindRoute.TeaCeremony) },
                                                onOpenProgress = { navigateTo(GotMindRoute.CalmProgress) }
                                            )
                                        }
                                        GotMindRoute.CalmBreathing, GotMindRoute.CalmQuickBreath -> {
                                            val viewModel: CalmSharedViewModel = hiltViewModel()
                                            if (route == GotMindRoute.CalmQuickBreath) {
                                                StartOnce { viewModel.startQuickBreathReset() }
                                            }
                                            val state by viewModel.breathingState.collectAsState()
                                            val prefs by viewModel.preferences.collectAsState()
                                            CalmBreathingScreen(
                                                state = state,
                                                audioEnabled = prefs.breathingAudioEnabled,
                                                onBackClick = { navigateTo(GotMindRoute.Back) },
                                                onToggleAudio = viewModel::toggleBreathingAudio,
                                                onSelectTechnique = viewModel::selectBreathingTechnique,
                                                onUpdateCustom = viewModel::updateCustomBreathing,
                                                onSelectDuration = viewModel::setBreathingDuration,
                                                onTogglePause = viewModel::toggleBreathingPause,
                                                onStop = {
                                                    viewModel.stopBreathing()
                                                    navigateTo(GotMindRoute.Back)
                                                }
                                            )
                                        }
                                        GotMindRoute.CalmGuidedMeditation, GotMindRoute.CalmFeaturedMeditation -> {
                                            val viewModel: CalmSharedViewModel = hiltViewModel()
                                            if (route == GotMindRoute.CalmFeaturedMeditation) {
                                                StartOnce {
                                                    viewModel.selectMeditationSession(
                                                        com.zoewave.probase.gotmind.data.catalog.ZenCatalog.featuredMeditation
                                                    )
                                                }
                                            }
                                            val playerState by viewModel.meditationState.collectAsState()
                                            val progressState by viewModel.progressState.collectAsState()
                                            CalmGuidedMeditationScreen(
                                                playerState = playerState,
                                                favoriteIds = progressState.favoriteExercises.map { it.id }.toSet(),
                                                onBackClick = { navigateTo(GotMindRoute.Back) },
                                                onSelectSession = { viewModel.selectMeditationSession(it) },
                                                onTogglePlay = viewModel::toggleMeditationPlay,
                                                onCompleteNow = viewModel::completeCurrentMeditationNow,
                                                onToggleFavorite = { session ->
                                                    viewModel.toggleFavoriteExercise(session.id, session.title, "meditation")
                                                }
                                            )
                                        }
                                        GotMindRoute.CalmSoundscapes -> {
                                            val viewModel: CalmSharedViewModel = hiltViewModel()
                                            val state by viewModel.soundscapesState.collectAsState()
                                            val savedMixes by viewModel.savedSoundMixes.collectAsState()
                                            CalmSoundscapesScreen(
                                                state = state,
                                                savedMixes = savedMixes,
                                                onBackClick = { navigateTo(GotMindRoute.Back) },
                                                onToggleSound = viewModel::toggleSoundscape,
                                                onToggleMixPlay = viewModel::toggleSoundMixPlay,
                                                onToggleSaveMix = viewModel::toggleSaveCurrentMix,
                                                onLoadSavedMix = viewModel::loadSavedMix,
                                                onToggleFavoritesView = viewModel::toggleShowFavoritesOnly
                                            )
                                        }
                                        GotMindRoute.CalmMindfulness -> {
                                            val viewModel: CalmSharedViewModel = hiltViewModel()
                                            val state by viewModel.mindfulnessState.collectAsState()
                                            CalmMindfulnessScreen(
                                                state = state,
                                                onBackClick = { navigateTo(GotMindRoute.Back) },
                                                onSelectExercise = viewModel::selectMindfulnessExercise,
                                                onNextStep = viewModel::nextMindfulnessStep,
                                                onPrevStep = viewModel::prevMindfulnessStep
                                            )
                                        }
                                        GotMindRoute.CalmQuietTime -> {
                                            val viewModel: CalmSharedViewModel = hiltViewModel()
                                            val state by viewModel.quietTimeState.collectAsState()
                                            val prefs by viewModel.preferences.collectAsState()
                                            CalmQuietTimeScreen(
                                                state = state,
                                                preferences = prefs,
                                                onBackClick = { navigateTo(GotMindRoute.Back) },
                                                onPickMinutes = viewModel::pickQuietMinutes,
                                                onToggleTimer = viewModel::toggleQuietTimer,
                                                onResetTimer = viewModel::resetQuietTimer,
                                                onToggleStartingBell = viewModel::setQuietStartingBell,
                                                onToggleEndingBell = viewModel::setQuietEndingBell,
                                                onCycleBackgroundSound = viewModel::cycleQuietBackgroundSound,
                                                onToggleSilentMode = viewModel::setQuietSilentMode,
                                                onToggleScreenDimming = viewModel::setQuietScreenDimming
                                            )
                                        }
                                        GotMindRoute.CalmProgress -> {
                                            val viewModel: CalmSharedViewModel = hiltViewModel()
                                            val state by viewModel.progressState.collectAsState()
                                            CalmProgressScreen(
                                                state = state,
                                                onCycleWeeklyGoal = viewModel::cycleWeeklyGoalTarget
                                            )
                                        }
                                        GotMindRoute.TeaCeremony -> {
                                            val viewModel: TeaViewModel = hiltViewModel()
                                            val state by viewModel.uiState.collectAsState()
                                            TeaCeremonyScreen(
                                                uiState = state,
                                                onToggleKettleSound = viewModel::toggleKettleSound,
                                                onSelectStage = viewModel::selectOverviewStage,
                                                onPrevStage = viewModel::prevOverviewStage,
                                                onNextStage = viewModel::nextOverviewStage,
                                                onStartRitual = { backStack.add(GotMindRoute.TeaRitualSession("spring")) },
                                                onOpenUtensilsGuide = { backStack.add(GotMindRoute.TeaUtensilsGuide) },
                                                onOpenSeasonalRituals = { backStack.add(GotMindRoute.SeasonalRituals) }
                                            )
                                        }
                                        GotMindRoute.SeasonalRituals -> {
                                            val viewModel: TeaViewModel = hiltViewModel()
                                            val state by viewModel.uiState.collectAsState()
                                            SeasonalRitualsScreen(
                                                uiState = state,
                                                onSelectSeason = viewModel::selectSeason,
                                                onBeginSeasonalRitual = { seasonId ->
                                                    backStack.add(GotMindRoute.TeaRitualSession(seasonId))
                                                },
                                                onBackClick = { backStack.removeAt(backStack.lastIndex) }
                                            )
                                        }
                                        is GotMindRoute.TeaRitualSession -> {
                                            val viewModel: TeaViewModel = hiltViewModel()
                                            val state by viewModel.uiState.collectAsState()
                                            if (state.activeSessionSeasonId != route.ritualId) {
                                                viewModel.startSession(route.ritualId)
                                            }
                                            TeaRitualSessionScreen(
                                                uiState = state,
                                                onToggleTimer = viewModel::toggleTimer,
                                                onResetTimer = viewModel::resetCurrentStepTimer,
                                                onNextStep = viewModel::nextSessionStep,
                                                onPrevStep = viewModel::prevSessionStep,
                                                onRepeatRitual = viewModel::restartSession,
                                                onToggleMicroStep = viewModel::toggleMicroStep,
                                                onToggleChime = viewModel::toggleChime,
                                                onReturnHome = { backStack.clear(); backStack.add(GotMindRoute.Home) },
                                                onBackClick = { backStack.removeAt(backStack.lastIndex) }
                                            )
                                        }
                                        GotMindRoute.TeaUtensilsGuide -> {
                                            val viewModel: TeaViewModel = hiltViewModel()
                                            val state by viewModel.uiState.collectAsState()
                                            TeaUtensilsGuideScreen(
                                                uiState = state,
                                                onSetServings = viewModel::setUtensilServings,
                                                onToggleUtensil = viewModel::toggleUtensilExpanded,
                                                onBeginRitual = { backStack.add(GotMindRoute.TeaCeremony) },
                                                onBackClick = { backStack.removeAt(backStack.lastIndex) }
                                            )
                                        }
                                        is GotMindRoute.LearnLessonDetail -> {
                                            val learnVm: LearnViewModel = hiltViewModel()
                                            val userState by learnVm.userState.collectAsState()
                                            val lessons by learnVm.lessons.collectAsState()
                                            val dailyLesson by learnVm.dailyDiscoveryLesson.collectAsState()
                                            val lesson = lessons.find { it.id == route.lessonId }
                                                ?: dailyLesson
                                                ?: lessons.firstOrNull()
                                            if (lesson != null) {
                                                LearnLessonDetailScreen(
                                                    lesson = lesson,
                                                    isBookmarked = userState.bookmarkedLessonIds.contains(lesson.id),
                                                    audioNarrationEnabled = userState.audioNarrationEnabled,
                                                    onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                                                    onToggleBookmark = { learnVm.toggleBookmark(lesson.id) },
                                                    onQuizAnswered = { learnVm.markLessonCompleted(lesson.id) },
                                                    onOpenZenSoundscape = { _ ->
                                                        backStack.add(GotMindRoute.CalmSoundscapes)
                                                    }
                                                )
                                            } else {
                                                androidx.compose.foundation.layout.Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                                ) {
                                                    androidx.compose.material3.CircularProgressIndicator()
                                                }
                                            }
                                        }
                                        GotMindRoute.LearnPaths -> {
                                            val learnVm: LearnViewModel = hiltViewModel()
                                            val userState by learnVm.userState.collectAsState()
                                            val paths by learnVm.paths.collectAsState()
                                            com.zoewave.probase.gotmind.features.learn.ui.PathsScreen(
                                                userState = userState,
                                                paths = paths,
                                                onOpenLearnLesson = { lessonId -> backStack.add(GotMindRoute.LearnLessonDetail(lessonId)) }
                                            )
                                        }
                                        GotMindRoute.LearnExplore -> {
                                            val learnVm: LearnViewModel = hiltViewModel()
                                            val subjects by learnVm.subjects.collectAsState()
                                            val lessons by learnVm.lessons.collectAsState()
                                            val crosswords by learnVm.crosswords.collectAsState()
                                            val challengeSelectedIndex by learnVm.challengeSelectedIndex.collectAsState()
                                            com.zoewave.probase.gotmind.features.learn.ui.ExploreScreen(
                                                onOpenLearnLesson = { lessonId -> backStack.add(GotMindRoute.LearnLessonDetail(lessonId)) },
                                                subjects = subjects,
                                                lessons = lessons,
                                                crosswords = crosswords,
                                                challengeSelectedIndex = challengeSelectedIndex,
                                                onAnswerChallenge = learnVm::answerCuriosityChallenge
                                            )
                                        }
                                        GotMindRoute.LearnSaved -> {
                                            val learnVm: LearnViewModel = hiltViewModel()
                                            val userState by learnVm.userState.collectAsState()
                                            val lessons by learnVm.lessons.collectAsState()
                                            val vocabularyWords by learnVm.vocabularyWords.collectAsState()
                                            val wordOfTheDay by learnVm.wordOfTheDay.collectAsState()
                                            com.zoewave.probase.gotmind.features.learn.ui.SavedScreen(
                                                userState = userState,
                                                onOpenLearnLesson = { lessonId -> backStack.add(GotMindRoute.LearnLessonDetail(lessonId)) },
                                                lessons = lessons,
                                                vocabularyWords = vocabularyWords,
                                                wordOfDay = wordOfTheDay,
                                                onToggleSaveWord = learnVm::toggleSavedWord
                                            )
                                        }
                                        GotMindRoute.LearnMyLearning -> {
                                            val learnVm: LearnViewModel = hiltViewModel()
                                            val userState by learnVm.userState.collectAsState()
                                            val allInterests by learnVm.allInterests.collectAsState()
                                            com.zoewave.probase.gotmind.features.learn.ui.MyLearningScreen(
                                                userState = userState,
                                                allInterests = allInterests,
                                                onToggleInterest = learnVm::toggleInterest,
                                                onToggleAudioNarration = learnVm::setAudioNarration
                                            )
                                        }
                                        GotMindRoute.Leaderboard -> {
                                            val memBloxVm: MemBloxViewModel = hiltViewModel()
                                            val mindWaveVm: MindWaveViewModel = hiltViewModel()
                                            val memBloxScores by memBloxVm.topScores.collectAsState()
                                            val mindWaveScores by mindWaveVm.topScores.collectAsState()
                                            
                                            LeaderboardScreen(
                                                uiState = com.zoewave.probase.gotmind.features.leaderboard.ui.LeaderboardUiState(
                                                    membloxScores = memBloxScores,
                                                    mindwaveScores = mindWaveScores
                                                ),
                                                onEvent = { event ->
                                                    when (event) {
                                                        com.zoewave.probase.gotmind.features.leaderboard.ui.LeaderboardEvent.ClearMemBlox -> memBloxVm.handleEvent(MemBloxEvent.ClearHallOfFame)
                                                        com.zoewave.probase.gotmind.features.leaderboard.ui.LeaderboardEvent.ClearMindWave -> mindWaveVm.handleEvent(MindWaveEvent.ClearHallOfFame)
                                                    }
                                                },
                                                navTo = navigateTo
                                            )
                                        }
                                        GotMindRoute.Settings -> {
                                            val memBloxVm: MemBloxViewModel = hiltViewModel()
                                            SettingsScreen(
                                                uiState = com.zoewave.probase.gotmind.features.settings.ui.SettingsUiState(
                                                    gameSettings = gameSettings,
                                                    themeSettings = themeSettings,
                                                    firebaseId = firebaseId
                                                ),
                                                onEvent = { event ->
                                                    when (event) {
                                                        is com.zoewave.probase.gotmind.features.settings.ui.SettingsScreenEvent.Settings -> settingsVm.handleEvent(event.event)
                                                        is com.zoewave.probase.gotmind.features.settings.ui.SettingsScreenEvent.MemBlox -> memBloxVm.handleEvent(event.event)
                                                    }
                                                },
                                                navTo = navigateTo
                                            )
                                        }
                                        GotMindRoute.GamesSettings -> {
                                            val memBloxVm: MemBloxViewModel = hiltViewModel()
                                            GamesSettingsScreen(
                                                gameSettings = gameSettings,
                                                onEvent = { event ->
                                                    when (event) {
                                                        is com.zoewave.probase.gotmind.features.settings.ui.SettingsScreenEvent.Settings -> settingsVm.handleEvent(event.event)
                                                        is com.zoewave.probase.gotmind.features.settings.ui.SettingsScreenEvent.MemBlox -> memBloxVm.handleEvent(event.event)
                                                    }
                                                },
                                                navTo = navigateTo
                                            )
                                        }
                                        GotMindRoute.LearnSettings -> {
                                            val learnVm: LearnViewModel = hiltViewModel()
                                            val userState by learnVm.userState.collectAsState()
                                            val allInterests by learnVm.allInterests.collectAsState()
                                            LearnSettingsScreen(
                                                interests = allInterests,
                                                selectedInterests = userState.selectedInterests,
                                                onToggleInterest = learnVm::toggleInterest,
                                                audioNarrationEnabled = userState.audioNarrationEnabled,
                                                onToggleAudioNarration = learnVm::setAudioNarration,
                                                navTo = navigateTo
                                            )
                                        }
                                        GotMindRoute.ZenSettings -> {
                                            val zenSettings by settingsVm.zenSettings.collectAsState()
                                            ZenSettingsScreen(
                                                zenSettings = zenSettings,
                                                onEvent = { event ->
                                                    when (event) {
                                                        is com.zoewave.probase.gotmind.features.settings.ui.SettingsScreenEvent.Settings -> settingsVm.handleEvent(event.event)
                                                        else -> {}
                                                    }
                                                },
                                                navTo = navigateTo
                                            )
                                        }
                                        
                                        GotMindRoute.GotMindClassic -> {
                                            val viewModel: GameViewModel = hiltViewModel()
                                            val state by viewModel.gameState.collectAsState()
                                            val topScores by viewModel.topScores.collectAsState()
                                            GameScreen(
                                                uiState = com.zoewave.probase.gotmind.mobile.ui.components.GotMindClassicUiState(
                                                    game = state,
                                                    topScores = topScores
                                                ),
                                                onEvent = { event ->
                                                    when (event) {
                                                        com.zoewave.probase.gotmind.mobile.ui.components.GotMindClassicEvent.GameOver -> viewModel.onGameOver()
                                                        com.zoewave.probase.gotmind.mobile.ui.components.GotMindClassicEvent.ResetGame -> viewModel.resetGame()
                                                        com.zoewave.probase.gotmind.mobile.ui.components.GotMindClassicEvent.NextStage -> viewModel.onNextStage()
                                                        is com.zoewave.probase.gotmind.mobile.ui.components.GotMindClassicEvent.ScoreUpdate -> viewModel.onScoreUpdate(event.delta)
                                                    }
                                                },
                                                navTo = navigateTo
                                            )
                                        }
                                        GotMindRoute.MemBlox -> {
                                            val viewModel: MemBloxViewModel = hiltViewModel()
                                            val state by viewModel.uiState.collectAsState()
                                            val topScores by viewModel.topScores.collectAsState()
                                            val engineType by viewModel.engineType.collectAsState()
                                            MemBloxScreen(
                                                uiState = com.zoewave.probase.gotmind.features.memblox.MemBloxUiState(
                                                    game = state,
                                                    topScores = topScores,
                                                    engineType = engineType
                                                ),
                                                onEvent = { event -> viewModel.handleEvent(event) },
                                                navTo = navigateTo
                                            )
                                        }
                                        GotMindRoute.SoundMind -> {
                                            val viewModel: MindWaveViewModel = hiltViewModel()
                                            val state by viewModel.uiState.collectAsState()
                                            MindWaveScreen(
                                                uiState = state,
                                                onEvent = { event -> viewModel.handleEvent(event) },
                                                navTo = navigateTo
                                            )
                                        }
                                        GotMindRoute.Back -> { /* Back is a signal, not a destination */ }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GotMindBottomBar(
    currentRoute: GotMindRoute,
    onNavigate: (GotMindRoute) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val selectedRoute = when (currentRoute) {
        GotMindRoute.Home -> null
        GotMindRoute.MemBlox, GotMindRoute.GotMindClassic, GotMindRoute.SoundMind -> GotMindRoute.Games
        GotMindRoute.LearnPaths, GotMindRoute.LearnExplore, GotMindRoute.LearnSaved, GotMindRoute.LearnMyLearning, is GotMindRoute.LearnLessonDetail -> GotMindRoute.Learn
        GotMindRoute.CalmBreathing, GotMindRoute.CalmQuickBreath,
        GotMindRoute.CalmGuidedMeditation, GotMindRoute.CalmFeaturedMeditation, GotMindRoute.CalmSoundscapes,
        GotMindRoute.CalmQuietTime, GotMindRoute.CalmMindfulness, GotMindRoute.CalmProgress,
        GotMindRoute.TeaCeremony, GotMindRoute.SeasonalRituals, GotMindRoute.TeaUtensilsGuide -> GotMindRoute.Calm
        else -> currentRoute
    }

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 8.dp
    ) {
        topLevelDestinations.forEach { dest ->
            val isSelected = selectedRoute == dest.route
            val (iconColor, indicatorColor) = when (dest.route) {
                GotMindRoute.Games -> {
                    val iconC = if (isDark) Color(0xFFFFB74D) else Color(0xFFE65100)
                    val indC = if (isDark) Color(0xFF5C3420) else Color(0xFFFFE0B2)
                    iconC to indC
                }
                GotMindRoute.Learn -> {
                    val iconC = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                    val indC = if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
                    iconC to indC
                }
                GotMindRoute.Calm -> {
                    val iconC = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4338CA)
                    val indC = if (isDark) Color(0xFF312E81) else Color(0xFFC7D2FE)
                    iconC to indC
                }
                else -> {
                    MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
                }
            }

            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(dest.route) },
                icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelResId)) },
                label = { Text(stringResource(dest.labelResId)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = iconColor,
                    selectedTextColor = iconColor,
                    indicatorColor = indicatorColor,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            )
        }
    }
}
