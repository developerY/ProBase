package com.zoewave.probase.zoebrew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(
    prefs: ZoeBrewPreferencesRepository
) : ViewModel() {
    /** Null until saved preferences have loaded; the splash screen stays up meanwhile. */
    val hasCompletedOnboarding: StateFlow<Boolean?> = prefs.customerSessionFlow
        .map { it.hasCompletedOnboarding }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
