package com.zoewave.probase.goswift.mobile.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.ThemeMode
import com.zoewave.probase.goswift.data.ThemeRepository
import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import com.zoewave.probase.goswift.data.caffeine.ReferenceLimitCalculator
import com.zoewave.probase.goswift.data.caffeine.ReferenceLimitSuggestion
import com.zoewave.probase.goswift.data.caffeine.UserCalculatorProfile
import com.zoewave.probase.goswift.data.health.HealthRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale
import java.util.Random
import java.util.UUID
import javax.inject.Inject
import kotlin.math.roundToInt

enum class MicrodoseQuantum(val label: String, val mgText: String, val mgValue: Double) {
    GENTLE_10MG("10mg\nGentle", "10mg", 10.0),
    STANDARD_15MG("15mg\nStandard", "15mg", 15.0),
    FOCUS_20MG("20mg\nFocus", "20mg", 20.0),
    SPRINT_25MG("25mg\nSprint", "25mg", 25.0);

    companion object {
        fun fromMgValue(mg: Double): MicrodoseQuantum {
            val rounded = mg.roundToInt()
            return entries.minByOrNull { kotlin.math.abs(it.mgValue.roundToInt() - rounded) } ?: STANDARD_15MG
        }

        fun fromMgText(text: String): MicrodoseQuantum {
            return entries.find { it.mgText == text } ?: STANDARD_15MG
        }
    }
}

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val unitSystem: MeasurementUnitSystem = MeasurementUnitSystem.METRIC,
    val calculatorProfile: UserCalculatorProfile = UserCalculatorProfile(),
    val referenceSuggestion: ReferenceLimitSuggestion =
        ReferenceLimitCalculator.suggestReferenceLimits(UserCalculatorProfile()),
    val dailyLimitMg: Double = 400.0,
    val halfLifeHours: Double = 5.0,
    val sleepThresholdMg: Double = 50.0,
    val hydrationTargetMl: Int = 2500,
    val microdoseQuantum: MicrodoseQuantum = MicrodoseQuantum.STANDARD_15MG,
    val curfewEnabled: Boolean = true,
    val onDeviceInferenceEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val isHealthConnectConnected: Boolean = false,
    val hasPartialHealthConnect: Boolean = false,
    val grantedHealthPermissionCount: Int = 0,
    val requiredHealthPermissions: Set<String> = emptySet(),
    val loggedShotCount: Int = 0,
    val loggedWaterCount: Int = 0,
    val loggedMealCount: Int = 0,
    val exportJsonPayload: String? = null,
    val toastMessage: String? = null
) {
    val hasLocalLogs: Boolean get() = loggedShotCount + loggedWaterCount + loggedMealCount > 0
}

@HiltViewModel
class SettingsViewModel private constructor(
    private val shotRepository: ShotRepository,
    private val themeRepository: ThemeRepository,
    private val preferencesRepository: PreferencesRepository,
    private val healthRepository: HealthRepository?,
    private val hydrationRepository: HydrationRepository?,
    private val nutritionRepository: NutritionRepository?,
    @Suppress("UNUSED_PARAMETER") constructorTag: Int
) : ViewModel() {

    @Inject
    constructor(
        shotRepository: ShotRepository,
        themeRepository: ThemeRepository,
        preferencesRepository: PreferencesRepository,
        healthRepository: HealthRepository,
        hydrationRepository: HydrationRepository,
        nutritionRepository: NutritionRepository
    ) : this(
        shotRepository = shotRepository,
        themeRepository = themeRepository,
        preferencesRepository = preferencesRepository,
        healthRepository = healthRepository,
        hydrationRepository = hydrationRepository,
        nutritionRepository = nutritionRepository,
        constructorTag = 0
    )

    constructor(
        shotRepository: ShotRepository,
        themeRepository: ThemeRepository,
        preferencesRepository: PreferencesRepository
    ) : this(
        shotRepository = shotRepository,
        themeRepository = themeRepository,
        preferencesRepository = preferencesRepository,
        healthRepository = null,
        hydrationRepository = null,
        nutritionRepository = null,
        constructorTag = 1
    )

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val pkFlow = combine(
                preferencesRepository.dailyLimitMg,
                preferencesRepository.halfLifeHours,
                preferencesRepository.sleepThresholdMg,
                preferencesRepository.hydrationTargetMl,
                preferencesRepository.microdoseQuantumMg
            ) { limit, halfLife, sleepThreshold, hydrationTarget, quantum ->
                PkPrefsTuple(limit, halfLife, sleepThreshold, hydrationTarget, quantum)
            }

            val profileFlow = combine(
                preferencesRepository.unitSystem,
                preferencesRepository.calculatorProfile
            ) { unitSystem, profile ->
                unitSystem to profile
            }

            val toggleFlow = combine(
                preferencesRepository.curfewEnabled,
                preferencesRepository.aiAdvisoryEnabled,
                preferencesRepository.hapticsEnabled
            ) { curfew, advisory, haptics ->
                Triple(curfew, advisory, haptics)
            }

            combine(
                themeRepository.themeMode,
                pkFlow,
                profileFlow,
                toggleFlow
            ) { theme, pk, (unitSystem, profile), toggles ->
                _uiState.value.copy(
                    themeMode = theme,
                    unitSystem = unitSystem,
                    calculatorProfile = profile,
                    referenceSuggestion = ReferenceLimitCalculator.suggestReferenceLimits(profile),
                    dailyLimitMg = pk.dailyLimitMg,
                    halfLifeHours = pk.halfLifeHours,
                    sleepThresholdMg = pk.sleepThresholdMg,
                    hydrationTargetMl = pk.hydrationTargetMl,
                    microdoseQuantum = MicrodoseQuantum.fromMgValue(pk.microdoseQuantumMg),
                    curfewEnabled = toggles.first,
                    onDeviceInferenceEnabled = toggles.second,
                    hapticsEnabled = toggles.third
                )
            }.collect { updated ->
                _uiState.update { current ->
                    updated.copy(
                        isHealthConnectConnected = current.isHealthConnectConnected,
                        hasPartialHealthConnect = current.hasPartialHealthConnect,
                        grantedHealthPermissionCount = current.grantedHealthPermissionCount,
                        requiredHealthPermissions = current.requiredHealthPermissions,
                        loggedShotCount = current.loggedShotCount,
                        loggedWaterCount = current.loggedWaterCount,
                        loggedMealCount = current.loggedMealCount,
                        exportJsonPayload = current.exportJsonPayload,
                        toastMessage = current.toastMessage
                    )
                }
            }
        }

        viewModelScope.launch {
            shotRepository.getAllShots().collect { shots ->
                _uiState.update { it.copy(loggedShotCount = shots.size) }
            }
        }

        hydrationRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeLocalLogCount().collect { count ->
                    _uiState.update { it.copy(loggedWaterCount = count) }
                }
            }
        }
        nutritionRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeLocalLogCount().collect { count ->
                    _uiState.update { it.copy(loggedMealCount = count) }
                }
            }
        }

        if (healthRepository != null) {
            viewModelScope.launch {
                try {
                    healthRepository.refreshPermissionState()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // Ignore when Health Connect SDK is unavailable
                }
            }
            viewModelScope.launch {
                healthRepository.permissionState.collect { permState ->
                    val required = permState.requiredCorePermissions.ifEmpty {
                        try {
                            healthRepository.buildSafePermissionRequestSet()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            emptySet()
                        }
                    }
                    val grantedCount = if (required.isNotEmpty()) {
                        permState.grantedPermissions.intersect(required).size
                    } else {
                        permState.grantedPermissions.size
                    }
                    _uiState.update {
                        it.copy(
                            isHealthConnectConnected = permState.isCoreSyncAuthorized,
                            hasPartialHealthConnect = !permState.isCoreSyncAuthorized && grantedCount > 0,
                            grantedHealthPermissionCount = grantedCount,
                            requiredHealthPermissions = required
                        )
                    }
                }
            }
        }
    }

    fun refreshHealthPermissions() {
        val repo = healthRepository ?: return
        viewModelScope.launch {
            try {
                repo.refreshPermissionState()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Ignore
            }
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        themeRepository.setThemeMode(themeMode)
    }

    fun onUnitSystemSelected(system: MeasurementUnitSystem) {
        viewModelScope.launch { preferencesRepository.setUnitSystem(system) }
    }

    fun onAgeChanged(ageYears: Int?) {
        viewModelScope.launch { preferencesRepository.setAgeYears(ageYears) }
    }

    fun onWeightKgChanged(weightKg: Double?) {
        viewModelScope.launch { preferencesRepository.setWeightKg(weightKg) }
    }

    fun onHeightCmChanged(heightCm: Double?) {
        viewModelScope.launch { preferencesRepository.setHeightCm(heightCm) }
    }

    fun onApplySuggestedLimit(dailyLimitMg: Double, hydrationTargetMl: Int?) {
        viewModelScope.launch {
            preferencesRepository.setDailyLimitMg(dailyLimitMg)
            hydrationTargetMl?.let { preferencesRepository.setHydrationTargetMl(it) }
            _uiState.update {
                it.copy(toastMessage = "Applied ${dailyLimitMg.roundToInt()} mg daily reference limit")
            }
        }
    }

    fun updateMicrodoseQuantum(quantum: MicrodoseQuantum) {
        viewModelScope.launch { preferencesRepository.setMicrodoseQuantumMg(quantum.mgValue) }
    }

    fun updateDailyLimitMg(limitMg: Double) {
        val rounded = ((limitMg.coerceIn(50.0, 600.0) / 5.0).roundToInt() * 5).toDouble()
        viewModelScope.launch { preferencesRepository.setDailyLimitMg(rounded) }
    }

    fun updateHalfLifeHours(hours: Double) {
        val rounded = ((hours.coerceIn(2.0, 10.0) * 2.0).roundToInt() / 2.0)
        viewModelScope.launch { preferencesRepository.setHalfLifeHours(rounded) }
    }

    fun updateSleepThresholdMg(thresholdMg: Double) {
        val rounded = ((thresholdMg.coerceIn(15.0, 100.0) / 5.0).roundToInt() * 5).toDouble()
        viewModelScope.launch { preferencesRepository.setSleepThresholdMg(rounded) }
    }

    fun updateHydrationTargetMl(targetMl: Int) {
        val rounded = ((targetMl.coerceIn(1500, 4000) / 50.0).roundToInt() * 50)
        viewModelScope.launch { preferencesRepository.setHydrationTargetMl(rounded) }
    }

    fun toggleCurfew(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setCurfewEnabled(enabled) }
    }

    fun toggleOnDeviceInference(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAiAdvisoryEnabled(enabled) }
    }

    fun toggleHaptics(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun exportLogsAsJson() {
        viewModelScope.launch {
            val shots = shotRepository.getAllShots().first()
            if (shots.isEmpty()) {
                _uiState.update { it.copy(toastMessage = "No caffeine logs available to export") }
                return@launch
            }
            val state = _uiState.value
            val json = buildExportJson(
                shots = shots,
                dailyLimitMg = state.dailyLimitMg,
                halfLifeHours = state.halfLifeHours,
                sleepThresholdMg = state.sleepThresholdMg
            )
            _uiState.update { it.copy(exportJsonPayload = json) }
        }
    }

    fun clearExportPayload() {
        _uiState.update { it.copy(exportJsonPayload = null) }
    }

    fun deleteAllLogs() {
        viewModelScope.launch {
            shotRepository.deleteAllShots()
            hydrationRepository?.deleteAllLocalLogs()
            nutritionRepository?.deleteAllLocalLogs()
            _uiState.update { it.copy(toastMessage = "Deleted all local logs") }
        }
    }

    fun generateDebugData() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val random = Random()
            val mgOptions = intArrayOf(15, 20, 25, 40, 65, 80)

            for (day in 0 until 21) {
                val dayStart = now - (day * 24 * 60 * 60 * 1000L)
                val shotsCount = 2 + random.nextInt(3)
                repeat(shotsCount) {
                    val randomOffset = kotlin.math.abs(random.nextLong()) % (12 * 60 * 60 * 1000L)
                    val shotTimestamp = dayStart - randomOffset
                    val mg = mgOptions[random.nextInt(mgOptions.size)]
                    shotRepository.addShot(
                        CaffeineShot(
                            id = UUID.randomUUID().toString(),
                            mg = mg,
                            timestamp = shotTimestamp,
                            sourceName = "Debug Seed",
                            isPlanned = false
                        )
                    )
                }
            }
            _uiState.update { it.copy(toastMessage = "Seeded 3 weeks of debug caffeine logs") }
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private data class PkPrefsTuple(
        val dailyLimitMg: Double,
        val halfLifeHours: Double,
        val sleepThresholdMg: Double,
        val hydrationTargetMl: Int,
        val microdoseQuantumMg: Double
    )

    companion object {
        internal fun buildExportJson(
            shots: List<CaffeineShot>,
            dailyLimitMg: Double,
            halfLifeHours: Double,
            sleepThresholdMg: Double
        ): String {
            val sb = StringBuilder()
            sb.append("{\n")
            sb.append("  \"app\": \"GoSwift\",\n")
            sb.append("  \"version\": \"0.1.0-alpha01\",\n")
            sb.append("  \"exportedAt\": \"").append(Instant.now().toString()).append("\",\n")
            sb.append("  \"settings\": {\n")
            sb.append("    \"dailyLimitMg\": ").append(String.format(Locale.US, "%.1f", dailyLimitMg)).append(",\n")
            sb.append("    \"halfLifeHours\": ").append(String.format(Locale.US, "%.1f", halfLifeHours)).append(",\n")
            sb.append("    \"sleepThresholdMg\": ").append(String.format(Locale.US, "%.1f", sleepThresholdMg)).append("\n")
            sb.append("  },\n")
            sb.append("  \"logs\": [\n")
            shots.forEachIndexed { index, shot ->
                sb.append("    {\n")
                sb.append("      \"id\": \"").append(escapeJson(shot.id)).append("\",\n")
                sb.append("      \"mg\": ").append(shot.mg).append(",\n")
                sb.append("      \"timestampEpochMs\": ").append(shot.timestamp).append(",\n")
                sb.append("      \"timestampIso\": \"").append(Instant.ofEpochMilli(shot.timestamp)).append("\",\n")
                sb.append("      \"sourceName\": \"").append(escapeJson(shot.sourceName)).append("\",\n")
                sb.append("      \"isPlanned\": ").append(shot.isPlanned).append("\n")
                sb.append("    }")
                if (index < shots.lastIndex) sb.append(",")
                sb.append("\n")
            }
            sb.append("  ]\n")
            sb.append("}")
            return sb.toString()
        }

        private fun escapeJson(value: String): String = buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
    }
}
