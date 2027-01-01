package com.zoewave.probase.goswift.wear

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.Lifecycle
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import com.zoewave.probase.goswift.data.sync.PhoneSnapshot
import com.zoewave.probase.goswift.data.sync.WatchLog
import org.junit.Rule
import org.junit.Test

/**
 * Puts a phone snapshot in the real Data Layer and reopens the watch app, which must show it.
 * Background delivery to PhoneSnapshotListenerService needs a paired phone. Run on an emulator:
 * this replaces the watch app's settings.
 */
class PhoneSnapshotSyncTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun phone_logs_settings_and_deletions_reach_the_watch() {
        val now = System.currentTimeMillis()
        val shot = WatchLog.Caffeine("sync-test-shot", now, "Espresso", 63)
        val water = WatchLog.Water("sync-test-water", now, 0.75)

        publish(snapshot(listOf(shot, water)))
        reopen()
        waitForText("Today 63/245 mg")
        scrollToText("Water: 750 / 1800 mL")

        publish(snapshot(listOf(shot, water), MeasurementUnitSystem.IMPERIAL))
        reopen()
        scrollToText("Water: 25 / 61 fl oz")

        publish(snapshot(emptyList()))
        reopen()
        scrollToText("Water: 0 / 1800 mL")
        scrollToText("Today 0/245 mg")
    }

    private fun snapshot(
        logs: List<WatchLog>,
        units: MeasurementUnitSystem = MeasurementUnitSystem.METRIC
    ) = PhoneSnapshot(
        logs = logs,
        dailyLimitMg = 245.0,
        halfLifeHours = 5.0,
        sleepThresholdMg = 50.0,
        hydrationTargetMl = 1800,
        unitSystem = units
    )

    private fun publish(snapshot: PhoneSnapshot) {
        val request = PutDataMapRequest.create(PhoneSnapshot.PATH)
            .apply { snapshot.writeTo(dataMap) }
            .asPutDataRequest()
            .setUrgent()
        Tasks.await(Wearable.getDataClient(composeTestRule.activity.applicationContext).putDataItem(request))
    }

    private fun reopen() {
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

    /** The watch list only composes rows near the screen, so scroll until the row has the text. */
    private fun scrollToText(text: String) = composeTestRule.waitUntil(timeoutMillis = 15_000) {
        runCatching {
            composeTestRule.onNode(hasScrollToNodeAction())
                .performScrollToNode(hasText(text, substring = true))
        }.isSuccess
    }

    private fun waitForText(text: String) = composeTestRule.waitUntil(timeoutMillis = 15_000) {
        composeTestRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    }
}
