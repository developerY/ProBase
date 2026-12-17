package com.zoewave.probase.goswift.mobile.settings.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import com.zoewave.probase.goswift.data.caffeine.ReferenceLimitCalculator
import com.zoewave.probase.goswift.data.caffeine.UserCalculatorProfile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CalculatorProfileSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun togglingMetricToImperialConvertsDisplayedWeightAndHeight() {
        var unitSystem by mutableStateOf(MeasurementUnitSystem.METRIC)
        val profile = UserCalculatorProfile(ageYears = 28, weightKg = 70.0, heightCm = 175.0)

        composeRule.setContent {
            MaterialTheme {
                CalculatorProfileSection(
                    profile = profile,
                    unitSystem = unitSystem,
                    configuredDailyLimitMg = 400.0,
                    suggestion = ReferenceLimitCalculator.suggestReferenceLimits(profile),
                    onUnitSystemSelected = { unitSystem = it },
                    onAgeChanged = {},
                    onWeightKgChanged = {},
                    onHeightCmChanged = {},
                    onApplySuggestedLimit = { _, _ -> }
                )
            }
        }

        // Initial Metric state
        composeRule.onNodeWithTag(CalculatorProfileTestTags.WEIGHT_INPUT).assertTextContains("70")
        composeRule.onNodeWithTag(CalculatorProfileTestTags.HEIGHT_CM_INPUT).assertTextContains("175")

        // Switch to Imperial -> 70 kg = 154.3 lb, 175 cm = 5 ft 9 in
        composeRule.onNodeWithTag(CalculatorProfileTestTags.UNIT_IMPERIAL).performClick()

        composeRule.onNodeWithTag(CalculatorProfileTestTags.WEIGHT_INPUT).assertTextContains("154.3")
        composeRule.onNodeWithTag(CalculatorProfileTestTags.HEIGHT_FT_INPUT).assertTextContains("5")
        composeRule.onNodeWithTag(CalculatorProfileTestTags.HEIGHT_IN_INPUT).assertTextContains("9")
    }

    @Test
    fun enteringAge17UpdatesSuggestionTo100mgAndApplyButtonWritesLimit() {
        var profile by mutableStateOf(UserCalculatorProfile(weightKg = 60.0))
        var configuredLimit by mutableDoubleStateOf(400.0)
        var appliedLimit: Double? = null
        var appliedHydration: Int? = null

        composeRule.setContent {
            MaterialTheme {
                CalculatorProfileSection(
                    profile = profile,
                    unitSystem = MeasurementUnitSystem.METRIC,
                    configuredDailyLimitMg = configuredLimit,
                    suggestion = ReferenceLimitCalculator.suggestReferenceLimits(profile),
                    onUnitSystemSelected = {},
                    onAgeChanged = { age -> profile = profile.copy(ageYears = age) },
                    onWeightKgChanged = { kg -> profile = profile.copy(weightKg = kg) },
                    onHeightCmChanged = { cm -> profile = profile.copy(heightCm = cm) },
                    onApplySuggestedLimit = { limit, hydration ->
                        appliedLimit = limit
                        appliedHydration = hydration
                        configuredLimit = limit
                    }
                )
            }
        }

        // Type age 17 -> switches suggestion to 100 mg teen cap
        composeRule.onNodeWithTag(CalculatorProfileTestTags.AGE_INPUT).performTextInput("17")

        composeRule.onNodeWithTag(CalculatorProfileTestTags.SUGGESTED_LIMIT_VALUE)
            .assertTextContains("100 mg / day")
        composeRule.onNodeWithTag(CalculatorProfileTestTags.APPLY_SUGGESTED_BUTTON)
            .assertIsEnabled()
            .performClick()

        assertEquals(100.0, appliedLimit ?: -1.0, 0.001)
        assertEquals(1800, appliedHydration)

        // Button transitions to disabled "Suggested limit applied" once configuredLimit matches
        composeRule.onNodeWithTag(CalculatorProfileTestTags.APPLY_SUGGESTED_BUTTON)
            .assertIsNotEnabled()
            .assertTextContains("Suggested limit applied")
    }

    @Test
    fun enteringAgeUnder16ShowsValidationErrorAndDoesNotUpdateProfile() {
        var latestEmittedAge: Int? = 20

        composeRule.setContent {
            MaterialTheme {
                CalculatorProfileSection(
                    profile = UserCalculatorProfile(ageYears = 20),
                    unitSystem = MeasurementUnitSystem.METRIC,
                    configuredDailyLimitMg = 400.0,
                    suggestion = ReferenceLimitCalculator.suggestReferenceLimits(UserCalculatorProfile(ageYears = 20)),
                    onUnitSystemSelected = {},
                    onAgeChanged = { latestEmittedAge = it },
                    onWeightKgChanged = {},
                    onHeightCmChanged = {},
                    onApplySuggestedLimit = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag(CalculatorProfileTestTags.AGE_INPUT).performTextClearance()
        composeRule.onNodeWithTag(CalculatorProfileTestTags.AGE_INPUT).performTextInput("14")

        composeRule.onNodeWithText("Enter an age between 16 and 120").assertIsDisplayed()
        assertEquals(null, latestEmittedAge)
    }
}
