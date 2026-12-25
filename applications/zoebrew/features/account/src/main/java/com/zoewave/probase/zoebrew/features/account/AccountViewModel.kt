package com.zoewave.probase.zoebrew.features.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.CustomerSession
import com.zoewave.probase.zoebrew.model.DietaryLabel
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AccountUiState(
    val session: CustomerSession? = null,
    val location: ZoeBrewLocation? = null,
    val isDeleted: Boolean = false
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val catalog: ZoeBrewCatalogSyncRepository,
    private val ordering: ZoeBrewOrderingRepository,
    private val prefs: ZoeBrewPreferencesRepository
) : ViewModel() {
    private val _isDeleted = MutableStateFlow(false)
    val uiState = combine(
        prefs.customerSessionFlow,
        ordering.selectedLocationFlow,
        _isDeleted
    ) { session, loc, deleted ->
        AccountUiState(session, loc, deleted)
    }.stateIn(viewModelScope, SharingStarted.Lazily, AccountUiState())

    fun signOutToGuest() {
        viewModelScope.launch {
            prefs.signOutToGuest()
        }
    }

    fun toggleDietaryPreference(tag: com.zoewave.probase.zoebrew.model.DietaryPreferenceTag) {
        viewModelScope.launch {
            prefs.toggleDietaryPreference(tag)
        }
    }

    fun requestAccountDeletion(confirmCode: String) {
        if (confirmCode == "DELETE") {
            viewModelScope.launch {
                ordering.requestAccountDeletion()
                _isDeleted.value = true
            }
        }
    }
}
