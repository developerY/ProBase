package com.zoewave.probase.gotmind.features.calm.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import com.zoewave.probase.gotmind.model.calm.GotMindMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class CalmScreensTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun calmScreen_displaysCorrectly() {
        composeTestRule.setContent {
            CalmScreen(
                mode = GotMindMode.ZEN,
                mindIntention = "",
                mindPromptIndex = 0,
                onMindIntentionChange = {},
                onCycleMindPrompt = {},
                onSaveMindReflection = {},
                onQuickBreathReset = {},
                onBeginMomentOfCalm = {},
                onOpenBreathing = {},
                onOpenMeditations = {},
                onOpenSoundscapes = {},
                onOpenQuietTime = {},
                onOpenMindfulness = {},
                onZenTeaClick = {},
                onOpenProgress = {}
            )
        }

        // Verify the 1-minute breath reset pill is displayed
        composeTestRule.onNodeWithTag("quick_breath_reset_chip").assertIsDisplayed()
        // Verify suggestion button
        composeTestRule.onNodeWithTag("home_begin_suggestion_button").assertIsDisplayed()
        // Verify all 4 explore cards
        composeTestRule.onNodeWithTag("explore_card_breathing").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explore_card_meditations").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explore_card_soundscapes").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explore_card_quiet_time").assertIsDisplayed()
        // Verify Mindfulness exercises full-width row
        composeTestRule.onNodeWithTag("explore_row_mindfulness").assertIsDisplayed()
    }

    @Test
    fun calmBreathingScreen_displaysTechniqueSelectors() {
        composeTestRule.setContent {
            CalmBreathingScreen(
                state = BreathingUiState(),
                audioEnabled = true,
                onBackClick = {},
                onToggleAudio = {},
                onSelectTechnique = {},
                onUpdateCustom = { _, _ -> },
                onSelectDuration = {},
                onTogglePause = {},
                onStop = {}
            )
        }

        // Verify techniques
        composeTestRule.onNodeWithTag("breathing_tech_relaxing").assertIsDisplayed()
        composeTestRule.onNodeWithTag("breathing_tech_slow").assertIsDisplayed()

        // Verify audio toggle
        composeTestRule.onNodeWithTag("breathing_audio_toggle").assertIsDisplayed()

        // Verify pause/start button
        composeTestRule.onNodeWithTag("breathing_pause_start_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("breathing_stop_button").assertIsDisplayed()
    }
}