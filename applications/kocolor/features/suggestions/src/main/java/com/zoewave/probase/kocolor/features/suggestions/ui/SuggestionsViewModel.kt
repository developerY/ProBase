package com.zoewave.probase.kocolor.features.suggestions.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.kocolor.data.FashionRepository
import com.zoewave.probase.kocolor.features.suggestions.data.SuggestionEngine
import com.zoewave.probase.core.model.ritual.FashionAdvice
import com.zoewave.probase.core.model.ritual.FashionProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class SuggestionsLoadingState {
    data object Idle : SuggestionsLoadingState()
    data object Loading : SuggestionsLoadingState()
    data class Success(val advice: FashionAdvice) : SuggestionsLoadingState()
    data object Error : SuggestionsLoadingState()
}

data class SuggestionsScreenUiState(
    val fashionProfile: FashionProfile? = null,
    val loadingState: SuggestionsLoadingState = SuggestionsLoadingState.Idle
)

sealed class SuggestionsEvent {
    data object OnRefreshClicked : SuggestionsEvent()
}

@HiltViewModel
class SuggestionsViewModel @Inject constructor(
    private val suggestionEngine: SuggestionEngine,
    private val fashionRepository: FashionRepository
) : ViewModel() {

    private val _loadingState = MutableStateFlow<SuggestionsLoadingState>(SuggestionsLoadingState.Idle)

    val uiState: StateFlow<SuggestionsScreenUiState> = combine(
        fashionRepository.getProfile(),
        _loadingState
    ) { profile, loadingState ->
        SuggestionsScreenUiState(
            fashionProfile = profile,
            loadingState = loadingState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SuggestionsScreenUiState()
    )

    fun onEvent(event: SuggestionsEvent) {
        when (event) {
            is SuggestionsEvent.OnRefreshClicked -> {
                getSuggestions()
            }
        }
    }

    fun getSuggestions(query: String? = null) {
        viewModelScope.launch {
            val profile = uiState.value.fashionProfile ?: return@launch
            _loadingState.value = SuggestionsLoadingState.Loading

            try {
                val result = suggestionEngine.getPersonalizedAdvice(profile, query)
                _loadingState.value = SuggestionsLoadingState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SuggestionsViewModel", "Failed to get suggestions", e)
                _loadingState.value = SuggestionsLoadingState.Error
            }
        }
    }
}
