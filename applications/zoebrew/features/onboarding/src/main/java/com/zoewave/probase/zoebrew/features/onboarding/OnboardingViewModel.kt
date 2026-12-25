package com.zoewave.probase.zoebrew.features.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val name: String = "",
    val email: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val isSubmitting: Boolean = false,
    /** Store picked before signing in, if any. */
    val chosenLocationName: String? = null
) {
    val canSubmit: Boolean
        get() = name.isNotBlank() && email.isNotBlank() && nameError == null && emailError == null && !isSubmitting
}

sealed interface OnboardingEvent {
    data class NameChanged(val name: String) : OnboardingEvent
    data class EmailChanged(val email: String) : OnboardingEvent
    data object SignIn : OnboardingEvent
    data object ContinueAsGuest : OnboardingEvent
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: ZoeBrewPreferencesRepository,
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {

    private val _name = MutableStateFlow("")
    private val _email = MutableStateFlow("")
    private val _isSubmitting = MutableStateFlow(false)

    val uiState = combine(_name, _email, _isSubmitting) { name, email, sub ->
        val nErr = if (name.isEmpty() || name.isNotBlank()) null else "Name cannot be blank"
        val eErr = if (email.isEmpty()) null else if (isValidEmail(email)) null else "Invalid email address"
        OnboardingUiState(name, email, nErr, eErr, sub)
    }.stateIn(viewModelScope, SharingStarted.Lazily, OnboardingUiState())

    private fun updateName(name: String) { _name.value = name }
    private fun updateEmail(email: String) { _email.value = email }

    private fun submitSignIn() {
        val name = _name.value
        val email = _email.value
        if (name.isBlank() || email.isBlank() || !isValidEmail(email)) return
        _isSubmitting.value = true
        viewModelScope.launch {
            ordering.signInMember(
                displayName = name,
                email = email
            )
            // This ViewModel outlives the sheet; the next person to sign in must start with an empty form.
            _name.value = ""
            _email.value = ""
            _isSubmitting.value = false
        }
    }

    private fun submitGuest() {
        _isSubmitting.value = true
        viewModelScope.launch {
            prefs.completeOnboardingAsGuest()
            _isSubmitting.value = false
        }
    }

    private fun isValidEmail(email: String): Boolean {
        return email.contains("@") && email.contains(".")
    }

    fun onEvent(event: OnboardingEvent) {
        when (event) {
            is OnboardingEvent.NameChanged -> updateName(event.name)
            is OnboardingEvent.EmailChanged -> updateEmail(event.email)
            OnboardingEvent.SignIn -> submitSignIn()
            OnboardingEvent.ContinueAsGuest -> submitGuest()
        }
    }
}
