package com.zoewave.probase.gotmind.model.calm

enum class GotMindMode {
    MIND, ZEN
}

enum class BreathingTechniqueId(
    val title: String,
    val defaultInhaleSec: Int,
    val holdAfterInhaleSec: Int,
    val defaultExhaleSec: Int,
    val holdAfterExhaleSec: Int,
    val paceSummary: String
) {
    RELAXING("Relaxing", 4, 0, 6, 0, "4s in · 6s out · No breath hold needed"),
    SLOW("Slow", 5, 0, 5, 0, "5s in · 5s out · No breath hold needed"),
    EQUAL("Equal-length", 4, 0, 4, 0, "4s in · 4s out · No breath hold needed"),
    BOX("Box (optional)", 4, 4, 4, 4, "4s in · 4s hold · 4s out · 4s hold"),
    CUSTOM("Custom", 4, 0, 6, 0, "4s in · 6s out · Custom pace")
}

enum class MeditationCategoryId {
    CALM, FOCUS, MINDFULNESS, GRATITUDE, SLEEP
}

data class MeditationSession(
    val id: String,
    val categoryId: MeditationCategoryId,
    val categoryName: String,
    val title: String,
    val description: String,
    val durationMinutes: Int,
    val guidanceSteps: List<String>
)

data class MeditationCategory(
    val id: MeditationCategoryId,
    val title: String,
    val description: String,
    val durationRangeLabel: String,
    val sessions: List<MeditationSession>
)

enum class SoundscapeId(val label: String) {
    OCEAN_WAVES("Ocean Waves"),
    RAIN("Rain"),
    FOREST("Forest"),
    GENTLE_RAINFALL("Gentle Rainfall"),
    WATER_STREAM("Water Stream"),
    NIGHT_AMBIENCE("Night Ambience")
}

data class SoundscapeItem(
    val id: SoundscapeId,
    val title: String,
    val imageUrl: String
)

data class MindfulnessStep(
    val title: String,
    val body: String
)

data class MindfulnessExercise(
    val id: String,
    val name: String,
    val subtitle: String,
    val nextActionLabel: String,
    val steps: List<MindfulnessStep>
)

data class MindPrompt(
    val id: String,
    val title: String,
    val prompt: String,
    val tag: String
)