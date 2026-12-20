package com.zoewave.probase.gotmind.apps.mobile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.zoewave.probase.gotmind.mobile.ui.components.LearnScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class LearnScreensTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun learnScreen_rendersDiscoveryAndExploreCards() {
        composeTestRule.setContent {
            LearnScreen()
        }

        composeTestRule.onNodeWithTag("quick_learn_discovery_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("learn_begin_discovery_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explore_card_science").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explore_card_mind").assertIsDisplayed()
    }
}
