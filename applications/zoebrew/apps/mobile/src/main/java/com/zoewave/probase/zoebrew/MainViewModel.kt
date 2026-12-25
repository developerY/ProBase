package com.zoewave.probase.zoebrew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.AppAvailabilityMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ConnectionState(
    val mode: AppAvailabilityMode = AppAvailabilityMode.ONLINE_LIVE,
    val isOnline: Boolean = true
)

@HiltViewModel
class MainViewModel @Inject constructor(
    prefs: ZoeBrewPreferencesRepository,
    private val catalog: ZoeBrewCatalogSyncRepository
) : ViewModel() {
    /** Null until saved preferences have loaded; the splash screen stays up meanwhile. */
    val hasCompletedOnboarding: StateFlow<Boolean?> = prefs.customerSessionFlow
        .map { it.hasCompletedOnboarding }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val connection: StateFlow<ConnectionState> =
        combine(catalog.availabilityModeFlow, catalog.isOnlineFlow, ::ConnectionState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConnectionState())

    init {
        // Onboarding also needs stores, so the catalog loads at launch rather than with Home.
        viewModelScope.launch {
            catalog.ensureSeeded()
            catalog.syncCatalogFromCdn()
        }
    }

    fun retrySync() {
        viewModelScope.launch { catalog.syncCatalogFromCdn(force = true) }
    }
}
