package com.zoewave.probase.zoebrew.features.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingFeatureHighlight(
    val id: String,
    val title: String,
    val description: String,
    val isDriveThrough: Boolean
)

data class OnboardingUiState(
    val heroImageUrl: String = ZoeBrewSeedCatalog.ONBOARDING_HERO_IMAGE_URL,
    val heroBlurHash: String = ZoeBrewSeedCatalog.ONBOARDING_HERO_BLURHASH,
    val highlights: List<OnboardingFeatureHighlight> = listOf(
        OnboardingFeatureHighlight(
            id = "drive_through",
            title = "24/7 Automated Drive-Through",
            description = "Order ahead, scan your QR at arrival, and collect from the window.",
            isDriveThrough = true
        ),
        OnboardingFeatureHighlight(
            id = "kiosk_cafe",
            title = "Walk-Up Kiosk & Flagship Café",
            description = "Skip the line with counter pickup, locker codes, or table QR ordering.",
            isDriveThrough = false
        )
    ),
    val showSignInSheet: Boolean = false,
    val memberNameInput: String = "Maya Lin",
    val memberEmailInput: String = "maya.lin@zoebrew-member.com"
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: ZoeBrewPreferencesRepository,
    private val catalogSyncRepository: ZoeBrewCatalogSyncRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            catalogSyncRepository.ensureSeeded()
        }
    }

    fun openSignInSheet() {
        _uiState.update { it.copy(showSignInSheet = true) }
    }

    fun dismissSignInSheet() {
        _uiState.update { it.copy(showSignInSheet = false) }
    }

    fun updateMemberName(value: String) {
        _uiState.update { it.copy(memberNameInput = value) }
    }

    fun updateMemberEmail(value: String) {
        _uiState.update { it.copy(memberEmailInput = value) }
    }

    fun confirmSignIn(onComplete: () -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            preferencesRepository.signInMember(
                displayName = state.memberNameInput,
                email = state.memberEmailInput
            )
            _uiState.update { it.copy(showSignInSheet = false) }
            onComplete()
        }
    }

    fun continueAsGuest(onComplete: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.completeOnboardingAsGuest()
            onComplete()
        }
    }
}
