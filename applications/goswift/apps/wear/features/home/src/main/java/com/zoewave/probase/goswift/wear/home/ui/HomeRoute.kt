package com.zoewave.probase.goswift.wear.home.ui

import com.zoewave.probase.goswift.data.caffeine.BodyMeasurementConverter
import com.zoewave.probase.goswift.features.main.graphics.LocalUnitSystem
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.google.android.horologist.annotations.ExperimentalHorologistApi
import com.google.android.horologist.compose.layout.ScalingLazyColumn
import com.google.android.horologist.compose.layout.ScalingLazyColumnState
import com.google.android.horologist.compose.layout.rememberColumnState
import com.zoewave.probase.goswift.features.main.navigation.GoSwiftDestination
import java.util.Locale

@OptIn(ExperimentalHorologistApi::class)
@Composable
fun HomeRoute(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    navigateTo: (GoSwiftDestination) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val columnState = rememberColumnState()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(HomeUiEvent.Refresh)
    }

    HomeDashboard(
        modifier = modifier,
        uiState = uiState,
        columnState = columnState,
        onLogClick = { navigateTo(GoSwiftDestination.Log) }
    )
}

@OptIn(ExperimentalHorologistApi::class)
@Composable
fun HomeDashboard(
    uiState: HomeUiState,
    columnState: ScalingLazyColumnState,
    onLogClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScalingLazyColumn(
        columnState = columnState,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            ListHeader {
                Text("GoSwift")
            }
        }

        when (uiState) {
            HomeUiState.Loading -> {
                item {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }
            }
            is HomeUiState.Success -> {
                item {
                    CaffeineChip(
                        remainingMg = uiState.currentCaffeineMg,
                        dailyConsumedMg = uiState.dailyConsumedMg,
                        dailyLimitMg = uiState.dailyLimitMg,
                        sleepReadyLabel = uiState.sleepReadyLabel
                    )
                }
                item {
                    Button(
                        onClick = onLogClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Quick Log")
                    }
                }
                item {
                    Card(
                        onClick = onLogClick,
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors()
                    ) {
                        val units = LocalUnitSystem.current
                        Text(
                            "Water: ${BodyMeasurementConverter.formatVolumeNumber(uiState.hydrationMl, units)} / " +
                                BodyMeasurementConverter.formatVolume(uiState.hydrationTargetMl, units)
                        )
                        WatchMeter(uiState.hydrationMl, uiState.hydrationTargetMl, WaterColor)
                    }
                }
                item {
                    Card(
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors()
                    ) {
                        Text("Sleep: ${uiState.sleepDuration}")
                    }
                }
                if (uiState.stepCount != null) {
                    item {
                        Card(
                            onClick = {},
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors()
                        ) {
                            Text("Steps: ${String.format(Locale.US, "%,d", uiState.stepCount)}")
                        }
                    }
                }
                item {
                    Card(
                        onClick = onLogClick,
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors()
                    ) {
                        Text("Calories: ${String.format(Locale.US, "%.0f", uiState.caloriesIntake)} kcal")
                    }
                }
            }
        }
    }
}

@Composable
fun CaffeineChip(
    remainingMg: Int,
    dailyConsumedMg: Int,
    dailyLimitMg: Int,
    sleepReadyLabel: String
) {
    Card(
        onClick = {},
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Est. Remaining", style = MaterialTheme.typography.labelSmall)
            Text(
                text = "$remainingMg mg",
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = "Today $dailyConsumedMg/$dailyLimitMg mg • $sleepReadyLabel",
                style = MaterialTheme.typography.labelSmall
            )
            WatchMeter(dailyConsumedMg, dailyLimitMg, CaffeineColor)
        }
    }
}

// Same colours as the phone's dark theme (GraphicsColors)
private val CaffeineColor = Color(0xFFF0655A)
private val WaterColor = Color(0xFF3987E5)

/** Decorative: the same numbers are always written above it. */
@Composable
private fun WatchMeter(value: Int, max: Int, color: Color) {
    Canvas(Modifier.fillMaxWidth().padding(top = 6.dp).height(6.dp)) {
        val inset = size.height / 2
        val track = size.width - size.height
        val share = (value.toFloat() / max.coerceAtLeast(1)).coerceIn(0f, 1f)
        drawLine(color.copy(alpha = 0.3f), Offset(inset, inset), Offset(inset + track, inset), size.height, StrokeCap.Round)
        if (share > 0f) {
            drawLine(color, Offset(inset, inset), Offset(inset + track * share, inset), size.height, StrokeCap.Round)
        }
    }
}
