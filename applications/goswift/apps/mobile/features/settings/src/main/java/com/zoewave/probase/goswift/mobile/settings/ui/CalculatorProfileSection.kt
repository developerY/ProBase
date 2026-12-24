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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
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
    var isAgeFocused by remember { mutableStateOf(false) }
    var ageText by remember { mutableStateOf(profile.ageYears?.toString().orEmpty()) }
    var ageError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile.ageYears) {
        if (!isAgeFocused) {
            ageText = profile.ageYears?.toString().orEmpty()
            ageError = null
        }
    }

    var isWeightFocused by remember(unitSystem) { mutableStateOf(false) }
    var weightText by remember(unitSystem) {
        mutableStateOf(
            profile.weightKg?.let { BodyMeasurementConverter.formatWeightDisplay(it, unitSystem) }.orEmpty()
        )
    }
    var weightError by remember(unitSystem) { mutableStateOf<String?>(null) }

    LaunchedEffect(profile.weightKg, unitSystem) {
        if (!isWeightFocused) {
            weightText = profile.weightKg
                ?.let { BodyMeasurementConverter.formatWeightDisplay(it, unitSystem) }
                .orEmpty()
            weightError = null
        }
    }

    var isHeightFocused by remember(unitSystem) { mutableStateOf(false) }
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

    LaunchedEffect(profile.heightCm, unitSystem) {
        if (!isHeightFocused) {
            heightCmText = profile.heightCm?.roundToInt()?.toString().orEmpty()
            val ftIn = profile.heightCm?.let { BodyMeasurementConverter.cmToFeetAndInches(it) }
            heightFtText = ftIn?.first?.toString().orEmpty()
            heightInText = ftIn?.second?.toString().orEmpty()
            heightError = null
        }
    }

    val isAlreadyApplied = abs(configuredDailyLimitMg - suggestion.suggestedDailyLimitMg) < 0.5
    val monoNumericStyle = MaterialTheme.typography.headlineSmall.copy(
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.Bold
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = "Reference Limit Calculator",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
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
                    if (filtered.isEmpty()) {
                        ageError = null
                        onAgeChanged(null)
                    } else {
                        val parsed = filtered.toIntOrNull()
                        if (parsed != null && parsed in BodyMeasurementConverter.MIN_AGE_YEARS..BodyMeasurementConverter.MAX_AGE_YEARS) {
                            ageError = null
                            onAgeChanged(parsed)
                        } else {
                            ageError = "Enter an age between ${BodyMeasurementConverter.MIN_AGE_YEARS} and ${BodyMeasurementConverter.MAX_AGE_YEARS}"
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
                    .onFocusChanged { isAgeFocused = it.isFocused }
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
                    if (filtered.isEmpty()) {
                        weightError = null
                        onWeightKgChanged(null)
                    } else {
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
                    .onFocusChanged { isWeightFocused = it.isFocused }
                    .testTag(CalculatorProfileTestTags.WEIGHT_INPUT)
            )

            // Optional Height Input (cm or ft + in)
            if (unitSystem == MeasurementUnitSystem.METRIC) {
                OutlinedTextField(
                    value = heightCmText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }.take(3)
                        heightCmText = filtered
                        if (filtered.isEmpty()) {
                            heightError = null
                            onHeightCmChanged(null)
                        } else {
                            val cm = filtered.toDoubleOrNull()
                            if (cm != null && cm in BodyMeasurementConverter.MIN_HEIGHT_CM..BodyMeasurementConverter.MAX_HEIGHT_CM) {
                                heightError = null
                                onHeightCmChanged(cm)
                            } else {
                                heightError = "Enter height between 120 and 230 cm"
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
                        .onFocusChanged { isHeightFocused = it.isFocused }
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
                                .onFocusChanged { isHeightFocused = it.isFocused }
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
                                .onFocusChanged { isHeightFocused = it.isFocused }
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
