package com.zoewave.probase.gotmind.model

import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
sealed interface GotMindRoute {
    // Top Level Destinations & Home Hub
    @Serializable data object Home : GotMindRoute
    @Serializable data object Games : GotMindRoute
    @Serializable data object Learn : GotMindRoute
    @Serializable data object LearnPaths : GotMindRoute
    @Serializable data object LearnExplore : GotMindRoute
    @Serializable data object LearnSaved : GotMindRoute
    @Serializable data object LearnMyLearning : GotMindRoute
    @Serializable data class LearnLessonDetail(val lessonId: String) : GotMindRoute
    @Serializable data object Calm : GotMindRoute
    @Serializable data object Leaderboard : GotMindRoute
    @Serializable data object Settings : GotMindRoute

    // Per-Pillar Settings Screens
    @Serializable data object GamesSettings : GotMindRoute
    @Serializable data object LearnSettings : GotMindRoute
    @Serializable data object ZenSettings : GotMindRoute

    // Fullscreen Game Screens
    @Serializable data object GotMindClassic : GotMindRoute
    @Serializable data object MemBlox : GotMindRoute
    @Serializable data object SoundMind : GotMindRoute

    @Serializable data object CalmBreathing : GotMindRoute
    /** Breathing screen that immediately starts the 1-minute reset. */
    @Serializable data object CalmQuickBreath : GotMindRoute
    @Serializable data object CalmGuidedMeditation : GotMindRoute
    /** Guided meditation screen that immediately starts the featured session. */
    @Serializable data object CalmFeaturedMeditation : GotMindRoute
    @Serializable data object CalmSoundscapes : GotMindRoute
    @Serializable data object CalmQuietTime : GotMindRoute
    @Serializable data object CalmMindfulness : GotMindRoute
    @Serializable data object CalmProgress : GotMindRoute

    // Tea Ritual Screens
    @Serializable data object TeaCeremony : GotMindRoute
    @Serializable data object SeasonalRituals : GotMindRoute
    @Serializable data class TeaRitualSession(val ritualId: String) : GotMindRoute
    @Serializable data object TeaUtensilsGuide : GotMindRoute

    @Serializable data object Back : GotMindRoute
}

data class TopLevelDestination(
    val route: GotMindRoute,
    val icon: ImageVector,
    val labelResId: Int
)
