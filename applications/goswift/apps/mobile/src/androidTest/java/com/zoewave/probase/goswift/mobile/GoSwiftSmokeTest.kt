package com.zoewave.probase.goswift.mobile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.zoewave.probase.goswift.mobile.ui.components.PreAlphaNoticeTestTags
import org.junit.Rule
import org.junit.Test

class GoSwiftSmokeTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun pre_alpha_notice_shows_on_launch_and_dismisses() {
        composeTestRule.onNodeWithText("Open Pre-Alpha Testing").assertIsDisplayed()
        composeTestRule.onNodeWithText("GoSwift is in active development.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Live Open Testing").assertIsDisplayed()

        composeTestRule.onNodeWithTag(PreAlphaNoticeTestTags.CONFIRM).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(PreAlphaNoticeTestTags.DIALOG).assertDoesNotExist()
    }

    @Test
    fun app_launches_and_navigates_to_settings() {
        composeTestRule.onNodeWithTag(PreAlphaNoticeTestTags.CONFIRM).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("HUMMINGBIRD FUEL").assertExists()
    }

    /** Regression: the Water tab crashed when Health Connect access had not been granted. */
    @Test
    fun log_tabs_open_without_health_connect_permission() {
        composeTestRule.onNodeWithTag(PreAlphaNoticeTestTags.CONFIRM).performClick()
        composeTestRule.onNodeWithText("Log").performClick()

        composeTestRule.onNodeWithText("Water").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Water today").assertIsDisplayed()

        composeTestRule.onNodeWithText("Calories").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Daily Calories").assertIsDisplayed()
    }
}
