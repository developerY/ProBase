package com.zoewave.probase.goswift.mobile.nutrition.ui

import com.zoewave.probase.goswift.data.stats.DayTotal

sealed interface NutritionUiState {
    object Loading : NutritionUiState
    data class Success(
        val dailyCalories: Double,
        val recentMeals: List<MealLog>,
        val todayByHour: List<Double> = List(24) { 0.0 },
        val weekTotals: List<DayTotal> = emptyList()
    ) : NutritionUiState
}

data class MealLog(
    val id: String,
    val name: String,
    val calories: Double,
    val timestamp: Long
)

sealed interface NutritionUiEvent {
    data class AddMeal(val name: String, val calories: Double) : NutritionUiEvent
    object Refresh : NutritionUiEvent
}
