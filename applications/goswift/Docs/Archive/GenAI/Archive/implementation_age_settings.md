### 1. Metric / Imperial Unit Conversion Helpers (`data/caffeine`)

Place this next to `UserCalculatorProfile` and `ReferenceLimitCalculator` so both `SettingsUiRoute` and unit tests share one canonical conversion path. Canonical values are always stored in DataStore as metric (`weightKg`, `heightCm`).

```kotlin
package com.zoewave.probase.goswift.data.caffeine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MeasurementUnitSystem {
    METRIC,
    IMPERIAL
}

object BodyMeasurementConverter {
    private const val LBS_PER_KG = 2.20462262185
    private const val CM_PER_INCH = 2.54
    private const val ML_PER_FL_OZ = 29.5735295625

    const val MIN_AGE_YEARS = 16
    const val MAX_AGE_YEARS = 120
    const val MIN_WEIGHT_KG = 30.0
    const val MAX_WEIGHT_KG = 250.0
    const val MIN_WEIGHT_LBS = 67.0   // 30.39 kg -> safely inside canonical range
    const val MAX_WEIGHT_LBS = 551.0  // 249.93 kg -> safely inside canonical range
    const val MIN_HEIGHT_CM = 120.0
    const val MAX_HEIGHT_CM = 230.0

    fun kgToLbs(kg: Double): Double {
        require(kg.isFinite() && kg >= 0.0) { "kg must be finite and non-negative." }
        return kg * LBS_PER_KG
    }

    fun lbsToKg(lbs: Double): Double {
        require(lbs.isFinite() && lbs >= 0.0) { "lbs must be finite and non-negative." }
        return lbs / LBS_PER_KG
    }

    /**
     * Converts centimeters to (feet, inches), carrying 12 inches cleanly into +1 foot
     * so 182.5 cm formats as (6, 0) instead of (5, 12).
     */
    fun cmToFeetAndInches(cm: Double): Pair<Int, Int> {
        require(cm.isFinite() && cm >= 0.0) { "cm must be finite and non-negative." }
        val totalInches = (cm / CM_PER_INCH).roundToInt()
        return (totalInches / 12) to (totalInches % 12)
    }

    fun feetAndInchesToCm(feet: Int, inches: Int): Double {
        require(feet >= 0 && inches in 0..11) { "feet must be >= 0 and inches in 0..11." }
        return (feet * 12 + inches) * CM_PER_INCH
    }

    fun mlToFlOz(ml: Int): Int {
        require(ml >= 0) { "ml must be non-negative." }
        return (ml / ML_PER_FL_OZ).roundToInt()
    }

    /**
     * Formats weight cleanly without trailing ".0" (e.g. 70.0 -> "70", 154.3 -> "154.3").
     */
    fun formatWeightDisplay(weightKg: Double, unitSystem: MeasurementUnitSystem): String {
        val value = when (unitSystem) {
            MeasurementUnitSystem.METRIC -> weightKg
            MeasurementUnitSystem.IMPERIAL -> kgToLbs(weightKg)
        }
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.roundToInt()) < 1e-6) {
            rounded.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    fun formatHydrationTarget(ml: Int, unitSystem: MeasurementUnitSystem): String =
        when (unitSystem) {
            MeasurementUnitSystem.METRIC -> "$ml mL"
            MeasurementUnitSystem.IMPERIAL -> "${mlToFlOz(ml)} fl oz"
        }
}

```

---

### 2. Compose UI Section for `SettingsUiRoute.kt`

Drop `CalculatorProfileSection` into your `SettingsUiRoute.kt` (inside the existing `LazyColumn` or scrollable `Column`). It adheres to GoSwift's **Warm Biometric Telemetry** dark design system (`surfaceContainer`, `1.dp` `outlineVariant` borders, `fontFeatureSettings = "tnum"` on readouts, `48.dp` minimum touch targets, zero blur shaders, and 200% font-scale-safe layout).

```kotlin
package com.zoewave.probase.goswift.mobile.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zoewave.probase.goswift.data.caffeine.BodyMeasurementConverter
import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import com.zoewave.probase.goswift.data.caffeine.ReferenceLimitSuggestion
import com.zoewave.probase.goswift.data.caffeine.UserCalculatorProfile
import kotlin.math.abs
import kotlin.math.roundToInt

object CalculatorProfileTestTags {
    const val UNIT_METRIC = "unit_system_metric"
    const val UNIT_IMPERIAL = "unit_system_imperial"
    const val AGE_INPUT = "calculator_age_input"
    const val WEIGHT_INPUT = "calculator_weight_input"
    const val HEIGHT_CM_INPUT = "calculator_height_cm_input"
    const val HEIGHT_FT_INPUT = "calculator_height_ft_input"
    const val HEIGHT_IN_INPUT = "calculator_height_in_input"
    const val SUGGESTED_LIMIT_VALUE = "suggested_daily_limit_value"
    const val SUGGESTED_BASIS_LABEL = "suggested_basis_label"
    const val APPLY_SUGGESTED_BUTTON = "apply_suggested_limit_button"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalculatorProfileSection(
    profile: UserCalculatorProfile,
    unitSystem: MeasurementUnitSystem,
    configuredDailyLimitMg: Double,
    suggestion: ReferenceLimitSuggestion,
    onUnitSystemSelected: (MeasurementUnitSystem) -> Unit,
    onAgeChanged: (Int?) -> Unit,
    onWeightKgChanged: (Double?) -> Unit,
    onHeightCmChanged: (Double?) -> Unit,
    onApplySuggestedLimit: (suggestedDailyLimitMg: Double, suggestedHydrationMl: Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    // Draft input states keyed by unitSystem so toggling Metric <-> Imperial reformats cleanly
    var ageText by remember(profile.ageYears == null) {
        mutableStateOf(profile.ageYears?.toString().orEmpty())
    }
    var ageError by remember { mutableStateOf<String?>(null) }

    var weightText by remember(unitSystem) {
        mutableStateOf(
            profile.weightKg?.let { BodyMeasurementConverter.formatWeightDisplay(it, unitSystem) }.orEmpty()
        )
    }
    var weightError by remember(unitSystem) { mutableStateOf<String?>(null) }

    var heightCmText by remember(unitSystem) {
        mutableStateOf(profile.heightCm?.roundToInt()?.toString().orEmpty())
    }
    val initialFtIn = remember(unitSystem, profile.heightCm) {
        profile.heightCm?.let { BodyMeasurementConverter.cmToFeetAndInches(it) }
    }
    var heightFtText by remember(unitSystem) {
        mutableStateOf(initialFtIn?.first?.toString().orEmpty())
    }
    var heightInText by remember(unitSystem) {
        mutableStateOf(initialFtIn?.second?.toString().orEmpty())
    }
    var heightError by remember(unitSystem) { mutableStateOf<String?>(null) }

    val isAlreadyApplied = abs(configuredDailyLimitMg - suggestion.suggestedDailyLimitMg) < 0.5
    val monoNumericStyle = MaterialTheme.typography.headlineSmall.copy(
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.Bold
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Unit System Toggle (FlowRow survives 200% font scale without clipping)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = "Calculator Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Stored locally on device • Never sent to AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    SegmentedButton(
                        selected = unitSystem == MeasurementUnitSystem.METRIC,
                        onClick = { onUnitSystemSelected(MeasurementUnitSystem.METRIC) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(CalculatorProfileTestTags.UNIT_METRIC)
                    ) {
                        Text("Metric")
                    }
                    SegmentedButton(
                        selected = unitSystem == MeasurementUnitSystem.IMPERIAL,
                        onClick = { onUnitSystemSelected(MeasurementUnitSystem.IMPERIAL) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(CalculatorProfileTestTags.UNIT_IMPERIAL)
                    ) {
                        Text("Imperial")
                    }
                }
            }

            // Age Input (16–120 years)
            OutlinedTextField(
                value = ageText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(3)
                    ageText = filtered
                    when {
                        filtered.isEmpty() -> {
                            ageError = null
                            onAgeChanged(null)
                        }
                        else -> {
                            val parsed = filtered.toIntOrNull()
                            if (parsed != null && parsed in BodyMeasurementConverter.MIN_AGE_YEARS..BodyMeasurementConverter.MAX_AGE_YEARS) {
                                ageError = null
                                onAgeChanged(parsed)
                            } else {
                                ageError = "Enter an age between ${BodyMeasurementConverter.MIN_AGE_YEARS} and ${BodyMeasurementConverter.MAX_AGE_YEARS}"
                            }
                        }
                    }
                },
                label = { Text("Age (years, optional)") },
                placeholder = { Text("16–120") },
                singleLine = true,
                isError = ageError != null,
                supportingText = {
                    Text(ageError ?: "Ages 16–17 use a 100 mg general teen reference cap")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(CalculatorProfileTestTags.AGE_INPUT)
            )

            // Weight Input (kg or lb)
            val weightUnitLabel = if (unitSystem == MeasurementUnitSystem.METRIC) "kg" else "lb"
            val weightRangeHint = if (unitSystem == MeasurementUnitSystem.METRIC) "30–250 kg" else "67–551 lb"

            OutlinedTextField(
                value = weightText,
                onValueChange = { raw ->
                    val filtered = sanitizeDecimalInput(raw, maxLength = 5)
                    weightText = filtered
                    when {
                        filtered.isEmpty() -> {
                            weightError = null
                            onWeightKgChanged(null)
                        }
                        else -> {
                            val parsed = filtered.toDoubleOrNull()
                            val canonicalKg = parsed?.let {
                                if (unitSystem == MeasurementUnitSystem.METRIC) it
                                else BodyMeasurementConverter.lbsToKg(it)
                            }
                            if (canonicalKg != null && canonicalKg in BodyMeasurementConverter.MIN_WEIGHT_KG..BodyMeasurementConverter.MAX_WEIGHT_KG) {
                                weightError = null
                                onWeightKgChanged(canonicalKg)
                            } else {
                                weightError = "Enter weight between $weightRangeHint"
                            }
                        }
                    }
                },
                label = { Text("Weight ($weightUnitLabel, optional)") },
                placeholder = { Text(weightRangeHint) },
                suffix = { Text(weightUnitLabel) },
                singleLine = true,
                isError = weightError != null,
                supportingText = weightError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(CalculatorProfileTestTags.WEIGHT_INPUT)
            )

            // Optional Height Input (cm or ft + in)
            if (unitSystem == MeasurementUnitSystem.METRIC) {
                OutlinedTextField(
                    value = heightCmText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }.take(3)
                        heightCmText = filtered
                        when {
                            filtered.isEmpty() -> {
                                heightError = null
                                onHeightCmChanged(null)
                            }
                            else -> {
                                val cm = filtered.toDoubleOrNull()
                                if (cm != null && cm in BodyMeasurementConverter.MIN_HEIGHT_CM..BodyMeasurementConverter.MAX_HEIGHT_CM) {
                                    heightError = null
                                    onHeightCmChanged(cm)
                                } else {
                                    heightError = "Enter height between 120 and 230 cm"
                                }
                            }
                        }
                    },
                    label = { Text("Height (cm, optional)") },
                    placeholder = { Text("120–230 cm") },
                    suffix = { Text("cm") },
                    singleLine = true,
                    isError = heightError != null,
                    supportingText = heightError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(CalculatorProfileTestTags.HEIGHT_CM_INPUT)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = heightFtText,
                            onValueChange = { raw ->
                                heightFtText = raw.filter { it.isDigit() }.take(1)
                                updateImperialHeight(
                                    ftText = heightFtText,
                                    inText = heightInText,
                                    onError = { heightError = it },
                                    onHeightCmChanged = onHeightCmChanged
                                )
                            },
                            label = { Text("Height (ft)") },
                            suffix = { Text("ft") },
                            singleLine = true,
                            isError = heightError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(CalculatorProfileTestTags.HEIGHT_FT_INPUT)
                        )
                        OutlinedTextField(
                            value = heightInText,
                            onValueChange = { raw ->
                                heightInText = raw.filter { it.isDigit() }.take(2)
                                updateImperialHeight(
                                    ftText = heightFtText,
                                    inText = heightInText,
                                    onError = { heightError = it },
                                    onHeightCmChanged = onHeightCmChanged
                                )
                            },
                            label = { Text("Inches") },
                            suffix = { Text("in") },
                            singleLine = true,
                            isError = heightError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(CalculatorProfileTestTags.HEIGHT_IN_INPUT)
                        )
                    }
                    heightError?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Suggested Reference Panel + "Apply suggested limit" CTA
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SUGGESTED REFERENCE LIMIT",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${suggestion.suggestedDailyLimitMg.roundToInt()} mg / day",
                            style = monoNumericStyle,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .testTag(CalculatorProfileTestTags.SUGGESTED_LIMIT_VALUE)
                                .semantics {
                                    contentDescription =
                                        "Suggested daily caffeine reference limit: ${suggestion.suggestedDailyLimitMg.roundToInt()} milligrams per day"
                                }
                        )

                        suggestion.suggestedHydrationTargetMl?.let { hydrationMl ->
                            Text(
                                text = "Water ref: ${BodyMeasurementConverter.formatHydrationTarget(hydrationMl, unitSystem)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = suggestion.basisLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag(CalculatorProfileTestTags.SUGGESTED_BASIS_LABEL)
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Button(
                        onClick = {
                            onApplySuggestedLimit(
                                suggestion.suggestedDailyLimitMg,
                                suggestion.suggestedHydrationTargetMl
                            )
                        },
                        enabled = !isAlreadyApplied,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag(CalculatorProfileTestTags.APPLY_SUGGESTED_BUTTON)
                    ) {
                        Text(
                            text = if (isAlreadyApplied) {
                                "Suggested limit applied"
                            } else {
                                "Apply suggested limit (${suggestion.suggestedDailyLimitMg.roundToInt()} mg)"
                            }
                        )
                    }

                    Text(
                        text = "Informational reference only — not medical advice. You can adjust your daily limit manually below at any time.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun sanitizeDecimalInput(raw: String, maxLength: Int): String {
    val sb = StringBuilder()
    var hasDecimal = false
    for (ch in raw) {
        if (sb.length >= maxLength) break
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '.' && !hasDecimal -> {
                hasDecimal = true
                sb.append(ch)
            }
        }
    }
    return sb.toString()
}

private fun updateImperialHeight(
    ftText: String,
    inText: String,
    onError: (String?) -> Unit,
    onHeightCmChanged: (Double?) -> Unit
) {
    if (ftText.isEmpty() && inText.isEmpty()) {
        onError(null)
        onHeightCmChanged(null)
        return
    }
    val ft = ftText.toIntOrNull()
    val inches = if (inText.isEmpty()) 0 else inText.toIntOrNull()
    if (ft == null || inches == null || inches !in 0..11) {
        onError("Enter valid feet and inches (0–11 in)")
        return
    }
    val cm = BodyMeasurementConverter.feetAndInchesToCm(ft, inches)
    if (cm in BodyMeasurementConverter.MIN_HEIGHT_CM..BodyMeasurementConverter.MAX_HEIGHT_CM) {
        onError(null)
        onHeightCmChanged(cm)
    } else {
        onError("Enter height between 4'0\" and 7'6\"")
    }
}

```

---

### 3. `SettingsViewModel` State & Callback Wiring

Add these state properties and handlers to your existing `SettingsUiState` and `SettingsViewModel` (backed by `PreferencesRepository` in Jetpack DataStore so every value persists across process death):

```kotlin
// Inside SettingsUiState:
val unitSystem: MeasurementUnitSystem = MeasurementUnitSystem.METRIC,
val calculatorProfile: UserCalculatorProfile = UserCalculatorProfile(),
val dailyLimitMg: Double = 400.0,
val referenceSuggestion: ReferenceLimitSuggestion =
    ReferenceLimitCalculator.suggestReferenceLimits(calculatorProfile)

// Inside SettingsViewModel:
fun onUnitSystemSelected(system: MeasurementUnitSystem) = viewModelScope.launch {
    preferencesRepository.setUnitSystem(system)
}

fun onAgeChanged(ageYears: Int?) = viewModelScope.launch {
    preferencesRepository.setAgeYears(ageYears)
}

fun onWeightKgChanged(weightKg: Double?) = viewModelScope.launch {
    preferencesRepository.setWeightKg(weightKg)
}

fun onHeightCmChanged(heightCm: Double?) = viewModelScope.launch {
    preferencesRepository.setHeightCm(heightCm)
}

fun onApplySuggestedLimit(dailyLimitMg: Double, hydrationTargetMl: Int?) = viewModelScope.launch {
    preferencesRepository.setDailyLimitMg(dailyLimitMg)
    hydrationTargetMl?.let { preferencesRepository.setHydrationTargetMl(it) }
}

```

---

### 4. Matching Unit Tests

#### A. Pure JVM Unit Tests (`data/src/test/.../ReferenceLimitCalculatorTest.kt`)

Covers all teen/adult brackets, weight scaling, caps, boundary validation, and Metric ↔ Imperial conversions (including inch-to-foot rollover).

```kotlin
package com.zoewave.probase.goswift.data.caffeine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReferenceLimitCalculatorTest {

    @Test
    fun `unset profile defaults to 400mg adult reference and null hydration`() {
        val result = ReferenceLimitCalculator.suggestReferenceLimits(UserCalculatorProfile())
        assertEquals(400.0, result.suggestedDailyLimitMg, 0.001)
        assertNull(result.suggestedHydrationTargetMl)
        assertTrue(result.basisLabel.contains("400 mg"))
    }

    @Test
    fun `age 16 to 17 without weight caps at 100mg teen reference`() {
        val result16 = ReferenceLimitCalculator.suggestReferenceLimits(UserCalculatorProfile(ageYears = 16))
        val result17 = ReferenceLimitCalculator.suggestReferenceLimits(UserCalculatorProfile(ageYears = 17))

        assertEquals(100.0, result16.suggestedDailyLimitMg, 0.001)
        assertEquals(100.0, result17.suggestedDailyLimitMg, 0.001)
        assertTrue(result16.basisLabel.contains("16–17"))
    }

    @Test
    fun `age 17 with low weight scales down below 100mg and clamps hydration floor to 1500mL`() {
        // 32 kg * 2.5 mg/kg = 80 mg; 32 kg * 30 mL/kg = 960 mL -> floored at 1500 mL
        val result = ReferenceLimitCalculator.suggestReferenceLimits(
            UserCalculatorProfile(ageYears = 17, weightKg = 32.0)
        )
        assertEquals(80.0, result.suggestedDailyLimitMg, 0.001)
        assertEquals(1500, result.suggestedHydrationTargetMl)
    }

    @Test
    fun `age 17 with higher weight never exceeds 100mg cap`() {
        // 60 kg * 2.5 mg/kg = 150 mg -> capped at 100 mg; hydration = 1800 mL
        val result = ReferenceLimitCalculator.suggestReferenceLimits(
            UserCalculatorProfile(ageYears = 17, weightKg = 60.0)
        )
        assertEquals(100.0, result.suggestedDailyLimitMg, 0.001)
        assertEquals(1800, result.suggestedHydrationTargetMl)
    }

    @Test
    fun `adult 18 plus scales by 5_7 mg per kg rounded to 5mg and caps at 400mg`() {
        // 50 kg * 5.7 = 285 mg; hydration = 1500 mL
        val lighterAdult = ReferenceLimitCalculator.suggestReferenceLimits(
            UserCalculatorProfile(ageYears = 25, weightKg = 50.0)
        )
        assertEquals(285.0, lighterAdult.suggestedDailyLimitMg, 0.001)
        assertEquals(1500, lighterAdult.suggestedHydrationTargetMl)

        // 80 kg * 5.7 = 456 mg -> capped at 400 mg; hydration = 2400 mL
        val heavierAdult = ReferenceLimitCalculator.suggestReferenceLimits(
            UserCalculatorProfile(ageYears = 30, weightKg = 80.0)
        )
        assertEquals(400.0, heavierAdult.suggestedDailyLimitMg, 0.001)
        assertEquals(2400, heavierAdult.suggestedHydrationTargetMl)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `profile rejects age below 16`() {
        UserCalculatorProfile(ageYears = 15)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `profile rejects out-of-range weight`() {
        UserCalculatorProfile(weightKg = 25.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `profile rejects NaN height`() {
        UserCalculatorProfile(heightCm = Double.NaN)
    }

    @Test
    fun `kg and lbs conversions round-trip accurately`() {
        val lbs = BodyMeasurementConverter.kgToLbs(70.0)
        assertEquals(154.32, lbs, 0.05)
        assertEquals(70.0, BodyMeasurementConverter.lbsToKg(lbs), 0.001)
        assertEquals("70", BodyMeasurementConverter.formatWeightDisplay(70.0, MeasurementUnitSystem.METRIC))
        assertEquals("154.3", BodyMeasurementConverter.formatWeightDisplay(70.0, MeasurementUnitSystem.IMPERIAL))
    }

    @Test
    fun `cm to feet and inches carries 12 inches cleanly into next foot`() {
        // 182.5 cm = 71.85 in -> rounds to 72 in -> 6 ft 0 in (not 5 ft 12 in)
        assertEquals(6 to 0, BodyMeasurementConverter.cmToFeetAndInches(182.5))
        assertEquals(5 to 9, BodyMeasurementConverter.cmToFeetAndInches(175.0))
        assertEquals(175.26, BodyMeasurementConverter.feetAndInchesToCm(5, 9), 0.01)
    }

    @Test
    fun `hydration formatting converts mL to fl oz in imperial mode`() {
        assertEquals("2100 mL", BodyMeasurementConverter.formatHydrationTarget(2100, MeasurementUnitSystem.METRIC))
        assertEquals("71 fl oz", BodyMeasurementConverter.formatHydrationTarget(2100, MeasurementUnitSystem.IMPERIAL))
    }
}

```

#### B. Compose UI Tests (`apps/mobile/features/settings/src/androidTest/.../CalculatorProfileSectionTest.kt`)

Verifies unit toggling, live calculation updates, invalid age rejection, and the **"Apply suggested limit"** button callback and disabled state.

```kotlin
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

```

### Verification Commands

Run the JVM math/conversion tests and compile the Compose UI test suite directly after wiring these files into `:applications:goswift:data` and `:applications:goswift:apps:mobile:features:settings`:

```bash
./gradlew :applications:goswift:data:testDebugUnitTest \
          :applications:goswift:apps:mobile:features:settings:compileDebugAndroidTestKotlin

```