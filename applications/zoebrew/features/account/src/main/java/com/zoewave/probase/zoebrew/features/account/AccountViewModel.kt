package com.zoewave.probase.zoebrew.features.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.zoewave.probase.zoebrew.model.CustomerSession
import com.zoewave.probase.zoebrew.model.DietaryPreferenceTag
import com.zoewave.probase.zoebrew.model.FavoriteDrinkPreset
import com.zoewave.probase.zoebrew.model.NotificationPreferences

data class AccountUiState(
    val session: CustomerSession? = null,
    val favorites: List<FavoriteDrinkPreset> = emptyList(),
    val dietaryPreferences: Set<DietaryPreferenceTag> = emptySet(),
    val notifications: NotificationPreferences = NotificationPreferences()
)

sealed interface AccountEvent {
    data object SignOut : AccountEvent
    data class ToggleDietaryPreference(val tag: DietaryPreferenceTag) : AccountEvent
    data class UpdateNotifications(val updated: NotificationPreferences) : AccountEvent
    data class DeleteData(val confirmation: String) : AccountEvent
}

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val ordering: ZoeBrewOrderingRepository,
    private val prefs: ZoeBrewPreferencesRepository
) : ViewModel() {
    val uiState = combine(
        prefs.customerSessionFlow,
        ordering.favoritesFlow,
        prefs.dietaryPreferencesFlow,
        prefs.notificationPreferencesFlow,
        ::AccountUiState
    ).stateIn(viewModelScope, SharingStarted.Lazily, AccountUiState())

    private fun signOutToGuest() {
        viewModelScope.launch { prefs.signOutToGuest() }
    }

    private fun toggleDietaryPreference(tag: DietaryPreferenceTag) {
        viewModelScope.launch { prefs.toggleDietaryPreference(tag) }
    }

    private fun updateNotifications(updated: NotificationPreferences) {
        viewModelScope.launch { prefs.updateNotificationPreferences(updated) }
    }

    private fun requestAccountDeletion(confirmCode: String) {
        if (confirmCode != DELETE_CONFIRMATION) return
        viewModelScope.launch { ordering.requestAccountDeletion() }
    }

    companion object {
        const val DELETE_CONFIRMATION = "DELETE"
    }

    fun onEvent(event: AccountEvent) {
        when (event) {
            AccountEvent.SignOut -> signOutToGuest()
            is AccountEvent.ToggleDietaryPreference -> toggleDietaryPreference(event.tag)
            is AccountEvent.UpdateNotifications -> updateNotifications(event.updated)
            is AccountEvent.DeleteData -> requestAccountDeletion(event.confirmation)
        }
    }
}
