package com.zoewave.probase.zoebrew.features.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val isSubmitting: Boolean = false
) {
    val canSubmit: Boolean
        get() = name.isNotBlank() && email.isNotBlank() && nameError == null && emailError == null && !isSubmitting
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: ZoeBrewPreferencesRepository
) : ViewModel() {

    private val _name = MutableStateFlow("")
    private val _email = MutableStateFlow("")
    private val _isSubmitting = MutableStateFlow(false)

    val uiState = combine(_name, _email, _isSubmitting) { name, email, sub ->
        val nErr = if (name.isEmpty() || name.isNotBlank()) null else "Name cannot be blank"
        val eErr = if (email.isEmpty()) null else if (isValidEmail(email)) null else "Invalid email address"
        OnboardingUiState(name, email, nErr, eErr, sub)
    }.stateIn(viewModelScope, SharingStarted.Lazily, OnboardingUiState())

    fun updateName(name: String) { _name.value = name }
    fun updateEmail(email: String) { _email.value = email }

    fun submitSignIn() {
        val name = _name.value
        val email = _email.value
        if (name.isBlank() || email.isBlank() || !isValidEmail(email)) return
        _isSubmitting.value = true
        viewModelScope.launch {
            prefs.signInMember(
                displayName = name,
                email = email
            )
            _isSubmitting.value = false
        }
    }

    fun submitGuest() {
        _isSubmitting.value = true
        viewModelScope.launch {
            prefs.completeOnboardingAsGuest()
            _isSubmitting.value = false
        }
    }

    private fun isValidEmail(email: String): Boolean {
        return email.contains("@") && email.contains(".")
    }
}
