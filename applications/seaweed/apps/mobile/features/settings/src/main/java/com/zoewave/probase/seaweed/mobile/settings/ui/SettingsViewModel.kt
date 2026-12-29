package com.zoewave.probase.seaweed.mobile.settings.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.installations.FirebaseInstallations
import com.zoewave.probase.seaweed.data.SeaweedDataManagementService
import com.zoewave.probase.seaweed.data.TestDataGenerator
import com.zoewave.probase.seaweed.data.UserSettingsRepository
import com.zoewave.probase.seaweed.mobile.settings.R
import com.zoewave.probase.seaweed.model.SeaweedThemeConfig
import com.zoewave.probase.seaweed.model.ThemeMode
import com.zoewave.probase.seaweed.model.UserSettings
import com.zoewave.probase.seaweed.model.navigation.SeaweedDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val userSettingsRepository: UserSettingsRepository,
    private val dataManagementService: SeaweedDataManagementService,
    private val testDataGenerator: TestDataGenerator,
) : ViewModel() {

    private val _firebaseDeviceId = MutableStateFlow("Loading...")
    private val _statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        userSettingsRepository.getUserSettings(),
        _firebaseDeviceId,
        _statusMessage
    ) { settings, deviceId, statusMessage ->
        SettingsUiState.Success(
            settings = settings,
            firebaseDeviceId = deviceId,
            statusMessage = statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState.Loading
    )

    init {
        fetchFirebaseDeviceId()
    }

    private fun fetchFirebaseDeviceId() {
        viewModelScope.launch {
            try {
                val id = FirebaseInstallations.getInstance().id.await()
                _firebaseDeviceId.value = id
            } catch (_: Exception) {
                _firebaseDeviceId.value = "Unavailable"
            }
        }
    }

    fun onEvent(event: SettingsUiEvent) {
        viewModelScope.launch {
            val currentSettings = (uiState.value as? SettingsUiState.Success)?.settings ?: UserSettings()
            when (event) {
                is SettingsUiEvent.UpdateTheme -> {
                    userSettingsRepository.saveUserSettings(currentSettings.copy(themeConfig = event.themeConfig))
                }
                is SettingsUiEvent.UpdateThemeMode -> {
                    userSettingsRepository.saveUserSettings(currentSettings.copy(themeMode = event.themeMode))
                }
                is SettingsUiEvent.UpdateIncome -> {
                    userSettingsRepository.saveUserSettings(currentSettings.copy(monthlyIncome = event.income.coerceAtLeast(0.0)))
                }
                SettingsUiEvent.ClearAllData -> {
                    executeDataOperation(R.string.applications_seaweed_apps_mobile_features_settings_status_wipe_ok) {
                        dataManagementService.wipeAllLocalDataAndReseed()
                    }
                }
                is SettingsUiEvent.ExportJsonToUri -> {
                    executeDataOperation(R.string.applications_seaweed_apps_mobile_features_settings_status_export_json_ok) {
                        val jsonPayload = dataManagementService.exportLedgerJson()
                        writeTextToUri(event.uri, jsonPayload)
                    }
                }
                is SettingsUiEvent.ExportCsvToUri -> {
                    executeDataOperation(R.string.applications_seaweed_apps_mobile_features_settings_status_export_csv_ok) {
                        val csvPayload = dataManagementService.exportTransactionsCsv()
                        writeTextToUri(event.uri, csvPayload)
                    }
                }
                is SettingsUiEvent.ImportJsonFromUri -> {
                    executeDataOperation(R.string.applications_seaweed_apps_mobile_features_settings_status_import_ok) {
                        val rawJson = readTextFromUri(event.uri)
                        dataManagementService.importLedgerJson(rawJson)
                    }
                }
                SettingsUiEvent.ConsumeStatusMessage -> {
                    _statusMessage.value = null
                }
                SettingsUiEvent.GenerateTestData -> {
                    testDataGenerator.generateThreeMonthsOfData()
                }
                is SettingsUiEvent.NavigateTo -> { /* Handled in Route */ }
            }
        }
    }

    private suspend fun executeDataOperation(
        successStringRes: Int,
        block: suspend () -> Unit
    ) {
        try {
            block()
            _statusMessage.value = appContext.getString(successStringRes)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (err: Exception) {
            _statusMessage.value = appContext.getString(
                R.string.applications_seaweed_apps_mobile_features_settings_status_error,
                err.message ?: err::class.java.simpleName
            )
        }
    }

    private suspend fun writeTextToUri(uri: Uri, content: String) = withContext(Dispatchers.IO) {
        val output = appContext.contentResolver.openOutputStream(uri)
            ?: throw IOException("Unable to open output stream")
        output.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }
    }

    private suspend fun readTextFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open input stream")
        input.bufferedReader(Charsets.UTF_8).use { reader ->
            reader.readText()
        }
    }
}

sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Success(
        val settings: UserSettings,
        val firebaseDeviceId: String = "",
        val statusMessage: String? = null
    ) : SettingsUiState
}

sealed interface SettingsUiEvent {
    data class UpdateTheme(val themeConfig: SeaweedThemeConfig) : SettingsUiEvent
    data class UpdateThemeMode(val themeMode: ThemeMode) : SettingsUiEvent
    data class UpdateIncome(val income: Double) : SettingsUiEvent
    data class ExportJsonToUri(val uri: Uri) : SettingsUiEvent
    data class ExportCsvToUri(val uri: Uri) : SettingsUiEvent
    data class ImportJsonFromUri(val uri: Uri) : SettingsUiEvent
    data object ConsumeStatusMessage : SettingsUiEvent
    data object GenerateTestData : SettingsUiEvent
    data object ClearAllData : SettingsUiEvent
    data class NavigateTo(val destination: SeaweedDestination) : SettingsUiEvent
}
