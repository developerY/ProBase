package com.zoewave.probase.zoebrew

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import com.zoewave.probase.zoebrew.designsystem.components.AppNotice
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCdnSyncOutcome
import com.zoewave.probase.zoebrew.data.repository.StoredData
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

@HiltViewModel
class MainViewModel @Inject constructor(
    prefs: ZoeBrewPreferencesRepository,
    private val catalog: ZoeBrewCatalogSyncRepository
) : ViewModel() {
    /** Null until saved preferences have loaded; the splash screen stays up meanwhile. */
    val hasCompletedOnboarding: StateFlow<Boolean?> = prefs.customerSessionFlow
        .map { it.hasCompletedOnboarding }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private enum class LoadState { IDLE, FIRST_LOAD, RETRYING, FAILED }

    private val loadState = MutableStateFlow(LoadState.FIRST_LOAD)
    private val dismissed = MutableStateFlow(emptySet<AppNotice>())

    val notice: StateFlow<AppNotice?> = combine(
        combine(catalog.availabilityModeFlow, catalog.isOnlineFlow, ::Pair),
        catalog.unreadableDataFlow,
        catalog.lastCdnSyncStatusFlow,
        loadState,
        dismissed
    ) { (mode, isOnline), unreadable, lastSync, load, hidden ->
        when {
            load == LoadState.RETRYING -> AppNotice.CHECKING
            load == LoadState.FAILED -> AppNotice.MENU_FAILED
            mode == AppAvailabilityMode.OFFLINE_FIRST_BOOT ->
                if (load == LoadState.FIRST_LOAD || isOnline) AppNotice.LOADING else AppNotice.OFFLINE_PREVIEW
            mode == AppAvailabilityMode.OFFLINE_CACHED -> AppNotice.OFFLINE
            StoredData.CATALOG in unreadable -> AppNotice.MENU_UNREADABLE
            StoredData.PERSONAL in unreadable && AppNotice.PERSONAL_DATA_UNREADABLE !in hidden ->
                AppNotice.PERSONAL_DATA_UNREADABLE
            lastSync is ZoeBrewCdnSyncOutcome.CachedFallback && AppNotice.MENU_NOT_UPDATED !in hidden ->
                AppNotice.MENU_NOT_UPDATED
            else -> null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // Onboarding also needs stores, so the catalog loads at launch rather than with Home.
        load(LoadState.FIRST_LOAD, force = false)
    }

    fun retry() {
        if (loadState.value == LoadState.RETRYING) return
        dismissed.value -= AppNotice.MENU_NOT_UPDATED
        load(LoadState.RETRYING, force = true)
    }

    fun dismissNotice() {
        notice.value?.let { dismissed.value += it }
    }

    private fun load(state: LoadState, force: Boolean) {
        loadState.value = state
        viewModelScope.launch {
            loadState.value = try {
                catalog.ensureSeeded()
                if (state == LoadState.FIRST_LOAD) loadState.value = LoadState.IDLE
                catalog.syncCatalogFromCdn(force = force)
                LoadState.IDLE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Reading or writing the catalog failed, e.g. because storage is full.
                LoadState.FAILED
            }
        }
    }
}
