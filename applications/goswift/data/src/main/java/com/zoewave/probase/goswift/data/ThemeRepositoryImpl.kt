package com.zoewave.probase.goswift.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThemeRepositoryImpl internal constructor(
    private val preferencesRepository: PreferencesRepository,
    private val scope: CoroutineScope
) : ThemeRepository {

    @Inject
    constructor(preferencesRepository: PreferencesRepository) : this(
        preferencesRepository = preferencesRepository,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    )

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    init {
        scope.launch {
            preferencesRepository.themeMode.collect { stored ->
                _themeMode.value = ThemeMode.fromLabel(stored)
            }
        }
    }

    override fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        scope.launch {
            preferencesRepository.setThemeMode(mode.name)
        }
    }
}
