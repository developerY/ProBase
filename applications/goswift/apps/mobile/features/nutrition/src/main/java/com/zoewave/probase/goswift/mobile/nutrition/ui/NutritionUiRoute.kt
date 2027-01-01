package com.zoewave.probase.goswift.mobile.nutrition.ui

import com.zoewave.probase.goswift.features.main.graphics.rememberLogHaptic
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zoewave.probase.goswift.features.main.graphics.BarChartCard
import com.zoewave.probase.goswift.features.main.graphics.GraphicCaption
import com.zoewave.probase.goswift.features.main.graphics.GraphicCard
import com.zoewave.probase.goswift.features.main.graphics.GraphicHeader
import com.zoewave.probase.goswift.features.main.graphics.GraphicsColors
import com.zoewave.probase.goswift.features.main.graphics.MeterBar
import com.zoewave.probase.goswift.features.main.graphics.hourBars
import com.zoewave.probase.goswift.features.main.graphics.weekBars
import com.zoewave.probase.goswift.mobile.nutrition.R
import com.zoewave.probase.goswift.mobile.nutrition.ui.components.CalorieBubbleContainer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun NutritionUiRoute(
    modifier: Modifier = Modifier,
    viewModel: NutritionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NutritionUiRoute(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier
    )
}

@Composable
internal fun NutritionUiRoute(
    uiState: NutritionUiState,
    onEvent: (NutritionUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    NutritionScreen(
        uiState = uiState,
        onEvent = onEvent,
        modifier = modifier
    )
}

@Composable
fun NutritionScreen(
    uiState: NutritionUiState,
    onEvent: (NutritionUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var foodName by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    val logHaptic = rememberLogHaptic()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (uiState) {
            NutritionUiState.Loading -> {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is NutritionUiState.Success -> {
                if (uiState.recentMeals.isNotEmpty()) {
                    CalorieBubbleContainer(
                        meals = uiState.recentMeals,
                        modifier = Modifier.height(220.dp)
                    )
                    GraphicCaption("Each bubble is a meal. Bigger bubbles have more calories.")
                    Spacer(Modifier.height(12.dp))
                }

                DailyCalorieCard(uiState.dailyCalories)
                
                Spacer(Modifier.height(24.dp))
                
                Text(stringResource(R.string.applications_goswift_apps_mobile_features_nutrition_log_meal), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = foodName,
                    onValueChange = { foodName = it },
                    label = { Text(stringResource(R.string.applications_goswift_apps_mobile_features_nutrition_food_name)) },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = calories,
                    onValueChange = { calories = it },
                    label = { Text(stringResource(R.string.applications_goswift_apps_mobile_features_nutrition_calories_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(Modifier.height(16.dp))
                
                Button(
                    onClick = {
                        val calValue = calories.toDoubleOrNull()
                        if (foodName.isNotBlank() && calValue != null) {
                            logHaptic()
                            onEvent(NutritionUiEvent.AddMeal(foodName, calValue))
                            foodName = ""
                            calories = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.applications_goswift_apps_mobile_features_nutrition_add_log))
                }

                Spacer(Modifier.height(24.dp))
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (uiState.recentMeals.isNotEmpty()) MealShareCard(uiState.recentMeals)
                    BarChartCard(
                        title = "When you ate today",
                        bars = hourBars(uiState.todayByHour),
                        unit = "kcal",
                        color = GraphicsColors.food
                    )
                    BarChartCard(
                        title = "Calories, last 7 days",
                        bars = weekBars(uiState.weekTotals),
                        unit = "kcal",
                        color = GraphicsColors.food,
                        initialSelection = uiState.weekTotals.lastIndex.takeIf { it >= 0 }
                    )
                }
                
                Spacer(Modifier.height(24.dp))
                
                Text(
                    text = stringResource(R.string.applications_goswift_apps_mobile_features_nutrition_recent_meals), 
                    style = MaterialTheme.typography.titleMedium, 
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(Modifier.height(8.dp))
                
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.recentMeals.forEach { log ->
                        MealLogItem(log)
                    }
                }
            }
        }
    }
}

/** The largest meals today, each as a share of today's calories. */
@Composable
private fun MealShareCard(meals: List<MealLog>) {
    val total = meals.sumOf { it.calories }
    GraphicCard {
        GraphicHeader("Where today's calories came from", "% of today")
        meals.sortedByDescending { it.calories }.take(5).forEach { meal ->
            val percent = if (total > 0.0) (meal.calories / total * 100).roundToInt() else 0
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        meal.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("$percent%", style = MaterialTheme.typography.bodyMedium)
                }
                MeterBar(meal.calories, total, GraphicsColors.food, "${meal.name}: $percent% of today's calories")
            }
        }
        if (meals.size > 5) GraphicCaption("Showing your 5 largest of ${meals.size} meals")
    }
}

@Composable
fun DailyCalorieCard(calories: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.applications_goswift_apps_mobile_features_nutrition_daily_calories), 
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = stringResource(R.string.applications_goswift_apps_mobile_features_nutrition_kcal_format, calories), 
                style = MaterialTheme.typography.displayMedium
            )
        }
    }
}

@Composable
fun MealLogItem(log: MealLog) {
    val time = Instant.ofEpochMilli(log.timestamp)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm"))
        
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(log.name, style = MaterialTheme.typography.bodyLarge)
                Text(time, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
            }
            Text(
                text = stringResource(R.string.applications_goswift_apps_mobile_features_nutrition_kcal_format, log.calories), 
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
