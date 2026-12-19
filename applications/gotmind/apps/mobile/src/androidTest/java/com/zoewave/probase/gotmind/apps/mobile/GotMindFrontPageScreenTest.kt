package com.zoewave.probase.gotmind.apps.mobile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.zoewave.probase.gotmind.mobile.ui.components.GotMindFrontPageScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class GotMindFrontPageScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun frontPageScreen_rendersHeaderAndCards() {
        composeTestRule.setContent {
            GotMindFrontPageScreen(
                onGamesClick = {},
                onLearnClick = {},
                onZenClick = {}
            )
        }

        composeTestRule.onNodeWithTag("front_page_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("front_page_games_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("front_page_learn_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("front_page_zen_card").assertIsDisplayed()
    }

    @Test
    fun frontPageScreen_cardClickTriggersCallback() {
        var gamesClicked = false
        var learnClicked = false
        var zenClicked = false

        composeTestRule.setContent {
            GotMindFrontPageScreen(
                onGamesClick = { gamesClicked = true },
                onLearnClick = { learnClicked = true },
                onZenClick = { zenClicked = true }
            )
        }

        composeTestRule.onNodeWithTag("front_page_games_card").performClick()
        assertTrue(gamesClicked)

        composeTestRule.onNodeWithTag("front_page_learn_card").performClick()
        assertTrue(learnClicked)

        composeTestRule.onNodeWithTag("front_page_zen_card").performClick()
        assertTrue(zenClicked)
    }
}
