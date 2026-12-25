package com.zoewave.probase.goswift.mobile.input.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun WaterLogRoute(
    modifier: Modifier = Modifier,
    viewModel: WaterLogViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Also picks up water logged on Home or in another app, and the start of a new day
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    WaterLogScreen(uiState = uiState, onLogWater = viewModel::logWater, modifier = modifier)
}

@Composable
fun WaterLogScreen(
    uiState: WaterLogUiState,
    onLogWater: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var customAmount by rememberSaveable { mutableStateOf("") }
    val customMl = customAmount.toIntOrNull()?.takeIf { it in 1..WaterLogViewModel.MAX_ENTRY_ML }
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault())

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Water today", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${uiState.totalMl} / ${uiState.targetMl} mL",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(progress = { uiState.progress }, modifier = Modifier.fillMaxWidth())
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(250, 500, 750).forEach { amountMl ->
                FilledTonalButton(
                    onClick = { onLogWater(amountMl) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("+$amountMl")
                }
            }
        }

        OutlinedTextField(
            value = customAmount,
            onValueChange = { customAmount = it },
            label = { Text("Custom amount (mL)") },
            supportingText = { Text("1 to ${WaterLogViewModel.MAX_ENTRY_ML} mL") },
            isError = customAmount.isNotBlank() && customMl == null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                customMl?.let(onLogWater)
                customAmount = ""
            },
            enabled = customMl != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text("Log Water")
        }

        if (uiState.recentLogs.isNotEmpty()) {
            Text("Today's logs", style = MaterialTheme.typography.titleMedium)
            uiState.recentLogs.take(10).forEach { log ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${log.amountMl} mL", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = timeFormatter.format(log.timestamp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
