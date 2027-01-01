package com.zoewave.probase.goswift.mobile.shots.ui

import com.zoewave.probase.goswift.mobile.shots.ui.components.CurfewNote
import com.zoewave.probase.goswift.features.main.graphics.rememberLogHaptic
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zoewave.probase.goswift.features.main.graphics.DrinkCup
import com.zoewave.probase.goswift.features.main.graphics.GraphicCaption
import com.zoewave.probase.goswift.features.main.graphics.GraphicCard
import com.zoewave.probase.goswift.features.main.graphics.GraphicHeader
import com.zoewave.probase.goswift.features.main.graphics.GraphicsColors
import com.zoewave.probase.goswift.features.main.graphics.MeterBar
import com.zoewave.probase.goswift.mobile.shots.ui.components.CaffeineClock
import com.zoewave.probase.goswift.mobile.shots.ui.components.ShotItem

@Composable
fun AddShotUiRoute(
    modifier: Modifier = Modifier,
    viewModel: AddShotViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val logHaptic = rememberLogHaptic()
    LaunchedEffect(uiState.lastLoggedMessage) {
        uiState.lastLoggedMessage?.let { msg ->
            logHaptic()
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.onEvent(AddShotUiEvent.ClearMessage)
        }
    }

    AddShotScreen(
        modifier = modifier,
        uiState = uiState,
        onEvent = viewModel::onEvent
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddShotScreen(
    modifier: Modifier = Modifier,
    uiState: AddShotUiState,
    onEvent: (AddShotUiEvent) -> Unit
) {
    val presets = listOf(
        "Microdose" to uiState.microdoseQuantumMg,
        "Green Tea" to 35,
        "Espresso" to 63,
        "Coffee" to 95,
        "Cold Brew" to 150
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CaffeineClock(
            shots = uiState.todayShots,
            halfLifeHours = uiState.halfLifeHours,
            modifier = Modifier.size(180.dp)
        )
        GraphicCaption(
            if (uiState.todayShots.isEmpty()) "Clock of today's caffeine. The hand shows the time now."
            else "Each dot is a drink in the last 12 hours. Its trail pales as the caffeine wears off, up to now."
        )

        Text(
            text = "Quick Beverage Presets",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Start)
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { (name, mg) ->
                AssistChip(
                    onClick = { onEvent(AddShotUiEvent.SelectPreset(name, mg)) },
                    label = { Text("$name (${mg}mg)") },
                    leadingIcon = { DrinkCup(fill = mg / presets.maxOf { it.second }.toFloat()) }
                )
            }
        }

        OutlinedTextField(
            value = uiState.sourceName,
            onValueChange = { onEvent(AddShotUiEvent.SourceChanged(it)) },
            label = { Text("Beverage / Source") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.mg,
            onValueChange = { onEvent(AddShotUiEvent.MgChanged(it)) },
            label = { Text("Caffeine (mg)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        val todayMg = uiState.todayShots.sumOf { it.mg }
        val pendingMg = uiState.mg.toIntOrNull() ?: 0
        val limitMg = uiState.dailyLimitMg.toInt()
        val afterText = "${todayMg + pendingMg} of $limitMg mg"
        GraphicCard {
            GraphicHeader("Today after this drink", afterText)
            MeterBar(
                value = todayMg.toDouble(),
                pending = pendingMg.toDouble(),
                max = uiState.dailyLimitMg,
                color = GraphicsColors.caffeine,
                description = "Today after this drink: $afterText"
            )
            val overMg = todayMg + pendingMg - limitMg
            GraphicCaption(
                if (overMg > 0) "$overMg mg over your daily limit"
                else "Solid: $todayMg mg logged. Pale: this drink, $pendingMg mg."
            )
        }

        uiState.curfewNote?.let { CurfewNote(it) }

        val validMg = (uiState.mg.toIntOrNull() ?: 0) in 1..600
        Button(
            onClick = { onEvent(AddShotUiEvent.SaveShot) },
            enabled = validMg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Log Caffeine Intake")
        }

        if (uiState.todayShots.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Today's Logged Doses",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start)
            )
            uiState.todayShots.forEach { shot ->
                ShotItem(
                    shot = shot,
                    onDelete = { onEvent(AddShotUiEvent.DeleteShot(shot.id)) }
                )
            }
        }
    }
}
