package com.zoewave.probase.goswift.wear.home.ui

sealed interface HomeUiState {
    object Loading : HomeUiState
    data class Success(
        val currentCaffeineMg: Int,
        val dailyConsumedMg: Int = 0,
        val dailyLimitMg: Int = 400,
        val sleepReadyLabel: String = "Ready now",
        val sleepDuration: String = "No data",
        val stepCount: Long? = null,
        val hydrationMl: Int = 0,
        val hydrationTargetMl: Int = 2500,
        val hydrationProgress: Double = 0.0,
        val caloriesIntake: Double = 0.0
    ) : HomeUiState
}

sealed interface HomeUiEvent {
    object Refresh : HomeUiEvent
}
