package com.zoewave.probase.goswift.mobile

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.zoewave.probase.goswift.data.sync.DataLayerWatchLogSender
import com.zoewave.probase.goswift.data.sync.PhoneSnapshot
import com.zoewave.probase.goswift.data.sync.WatchLog
import com.zoewave.probase.goswift.mobile.ui.components.PreAlphaNoticeTestTags
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.util.UUID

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

    /**
     * Queues logs in the real Data Layer as the watch does, then reopens the app, which must
     * import them. Background delivery to WatchLogListenerService needs a paired watch, because Play
     * services does not start the service for items created on the same device.
     * Leaves 1 mL of water and 1 mg of caffeine in the debug app.
     */
    @Test
    fun queued_watch_logs_are_imported_when_app_reopens() {
        composeTestRule.onNodeWithTag(PreAlphaNoticeTestTags.CONFIRM).performClick()
        composeTestRule.onNodeWithText("Log").performClick()
        composeTestRule.onNodeWithText("Water").performClick()

        val now = System.currentTimeMillis()
        val water = WatchLog.Water(UUID.randomUUID().toString(), now, 0.001)
        val caffeine = WatchLog.Caffeine(UUID.randomUUID().toString(), now, "Watch sync test", 1)
        val context = composeTestRule.activity.applicationContext
        runBlocking {
            DataLayerWatchLogSender(context).send(water)
            DataLayerWatchLogSender(context).send(caffeine)
        }

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule.onAllNodesWithText("1 mL").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Schedule").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule.onAllNodesWithText("Watch sync test", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** The app must publish its logs and settings for the watch without any user action. */
    @Test
    fun phone_snapshot_is_published_for_the_watch() {
        val dataClient = Wearable.getDataClient(composeTestRule.activity.applicationContext)
        val uri = Uri.parse("wear://*${PhoneSnapshot.PATH}")
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            val buffer = Tasks.await(dataClient.getDataItems(uri))
            try {
                buffer.any { PhoneSnapshot.readFrom(DataMapItem.fromDataItem(it).dataMap) != null }
            } finally {
                buffer.release()
            }
        }
    }
}
