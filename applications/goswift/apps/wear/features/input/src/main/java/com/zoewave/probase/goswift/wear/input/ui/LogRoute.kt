package com.zoewave.probase.goswift.wear.input.ui

import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import com.zoewave.probase.goswift.data.caffeine.BodyMeasurementConverter
import com.zoewave.probase.goswift.features.main.graphics.rememberLogHaptic
import com.zoewave.probase.goswift.features.main.graphics.LocalUnitSystem
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.Text
import com.google.android.horologist.annotations.ExperimentalHorologistApi
import com.google.android.horologist.compose.layout.ScalingLazyColumn
import com.google.android.horologist.compose.layout.rememberColumnState

@OptIn(ExperimentalHorologistApi::class)
@Composable
fun LogRoute(
    modifier: Modifier = Modifier,
    shotsViewModel: AddShotViewModel = hiltViewModel(),
    hydrationViewModel: HydrationViewModel = hiltViewModel(),
    nutritionViewModel: NutritionViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val columnState = rememberColumnState()
    var isLogging by remember { mutableStateOf(false) }
    val logHaptic = rememberLogHaptic()
    val units = LocalUnitSystem.current

    ScalingLazyColumn(
        columnState = columnState,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            ListHeader {
                Text("Quick Log")
            }
        }

        // Caffeine Section
        item {
            Text("Caffeine (mg)", style = MaterialTheme.typography.labelMedium)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(20 to "Micro 20mg", 40 to "Tea 40mg", 80 to "Espresso 80mg").forEach { (mg, label) ->
                    Button(
                        enabled = !isLogging,
                        onClick = {
                            isLogging = true
                            logHaptic()
                            shotsViewModel.quickLogShot(
                                mgValue = mg,
                                sourceName = label,
                                onComplete = onBack
                            )
                        }
                    ) {
                        Text("$mg")
                    }
                }
            }
        }

        // Water Section
        item {
            Text("Water (${BodyMeasurementConverter.volumeUnit(units)})", style = MaterialTheme.typography.labelMedium)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val amounts = if (units == MeasurementUnitSystem.METRIC) {
                    listOf(250 to "250", 500 to "500")
                } else {
                    listOf(8, 16).map { BodyMeasurementConverter.flOzToMl(it) to "$it" }
                }
                amounts.forEach { (amountMl, label) ->
                    Button(
                        enabled = !isLogging,
                        onClick = {
                            isLogging = true
                            logHaptic()
                            hydrationViewModel.quickLogWater(
                                liters = amountMl / 1000.0,
                                onComplete = onBack
                            )
                        }
                    ) {
                        Text(label)
                    }
                }
            }
        }

        // Calories Section
        item {
            Text("Meals (kcal)", style = MaterialTheme.typography.labelMedium)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Quick Snack" to 200.0, "Quick Meal" to 500.0).forEach { (name, kcal) ->
                    Button(
                        enabled = !isLogging,
                        onClick = {
                            isLogging = true
                            logHaptic()
                            nutritionViewModel.quickLogMeal(
                                name = name,
                                calories = kcal,
                                onComplete = onBack
                            )
                        }
                    ) {
                        Text("${kcal.toInt()}")
                    }
                }
            }
        }

        item {
            OutlinedButton(
                enabled = !isLogging,
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Back")
            }
        }
    }
}
