package com.zoewave.probase.zoebrew.features.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.zoewave.probase.zoebrew.data.domain.CalculatedCustomization
import com.zoewave.probase.zoebrew.data.domain.CustomizationCalculator
import com.zoewave.probase.zoebrew.model.ModifierGroup
import com.zoewave.probase.zoebrew.model.Product

data class CustomizeUiState(
    val product: Product? = null,
    val quantity: Int = 1,
    val evaluated: CalculatedCustomization? = null,
    val isEditing: Boolean = false,
    val isFavorite: Boolean = false,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val isAdded: Boolean = false,
    val error: String? = null
) {
    val canSubmit: Boolean
        get() = evaluated?.isValid == true && product?.isPlaceholder == false && !product.isSoldOut && !isSubmitting
    val totalCents: Long
        get() = (evaluated?.unitPriceCents ?: 0L) * quantity
}

sealed interface CustomizeEvent {
    data class ToggleOption(val group: ModifierGroup, val optionId: String) : CustomizeEvent
    data class ChangeQuantity(val delta: Int) : CustomizeEvent
    data object ToggleFavorite : CustomizeEvent
    data object Submit : CustomizeEvent
}

@HiltViewModel
class CustomizeDrinkViewModel @Inject constructor(
    private val catalog: ZoeBrewCatalogSyncRepository,
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {

    private data class Draft(
        val productId: String? = null,
        val editingCartItemId: String? = null,
        /** Null means the customer hasn't changed anything, so the product's defaults apply. */
        val selections: Map<String, List<String>>? = null,
        val quantity: Int = 1,
        val isReady: Boolean = false,
        val isSubmitting: Boolean = false,
        val isAdded: Boolean = false,
        val error: String? = null
    ) {
        fun selectionsFor(product: Product) = selections ?: CustomizationCalculator.defaultSelections(product)
    }

    private val draft = MutableStateFlow(Draft())
    private var isInitialized = false

    fun initialize(productId: String, editingCartItemId: String?, useFavorite: Boolean = false) {
        if (isInitialized) return
        isInitialized = true
        viewModelScope.launch {
            val cartItem = editingCartItemId?.let { id ->
                ordering.cartItemsFlow.first().firstOrNull { it.cartItemId == id }
            }
            val favorite = if (useFavorite) {
                ordering.favoritesFlow.first().firstOrNull { it.productId == productId }
            } else {
                null
            }
            draft.value = Draft(
                productId = productId,
                editingCartItemId = cartItem?.cartItemId,
                selections = cartItem?.selectedOptionsByGroup ?: favorite?.selectedOptionsByGroup,
                quantity = cartItem?.quantity ?: 1,
                isReady = true
            )
        }
    }

    private fun toggleOption(group: ModifierGroup, optionId: String) {
        val product = uiState.value.product ?: return
        draft.update { current ->
            val selections = current.selectionsFor(product)
            val chosen = selections[group.groupId].orEmpty()
            val next = when {
                optionId in chosen ->
                    if (group.isRequired && chosen.size <= group.minSelections) chosen else chosen - optionId
                group.maxSelections == 1 -> listOf(optionId)
                chosen.size < group.maxSelections -> chosen + optionId
                else -> chosen
            }
            current.copy(selections = selections + (group.groupId to next), error = null)
        }
    }

    private fun changeQuantity(delta: Int) = draft.update { it.copy(quantity = (it.quantity + delta).coerceAtLeast(1)) }

    private fun toggleFavorite() {
        val product = uiState.value.product ?: return
        val evaluated = uiState.value.evaluated ?: return
        viewModelScope.launch { ordering.toggleFavoriteDrink(product, evaluated.selectedOptionsByGroup) }
    }

    private fun submit() {
        val product = uiState.value.product ?: return
        if (!uiState.value.canSubmit || draft.value.isSubmitting) return
        val submitted = draft.updateAndGet { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val result = ordering.addOrUpdateCustomizedProduct(
                product = product,
                selectedOptionsByGroup = submitted.selectionsFor(product),
                quantity = submitted.quantity,
                editingCartItemId = submitted.editingCartItemId
            )
            draft.update {
                it.copy(isSubmitting = false, isAdded = result.isSuccess, error = result.exceptionOrNull()?.message)
            }
        }
    }

    val uiState = combine(catalog.productsFlow, ordering.favoritesFlow, draft) { products, favorites, current ->
        val product = products.firstOrNull { it.productId == current.productId }
        CustomizeUiState(
            product = product,
            quantity = current.quantity,
            evaluated = product?.let { CustomizationCalculator.evaluate(it, current.selectionsFor(it)) },
            isEditing = current.editingCartItemId != null,
            isFavorite = favorites.any { it.productId == current.productId },
            isLoading = !current.isReady || products.isEmpty(),
            isSubmitting = current.isSubmitting,
            isAdded = current.isAdded,
            error = current.error
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CustomizeUiState())

    fun onEvent(event: CustomizeEvent) {
        when (event) {
            is CustomizeEvent.ToggleOption -> toggleOption(event.group, event.optionId)
            is CustomizeEvent.ChangeQuantity -> changeQuantity(event.delta)
            CustomizeEvent.ToggleFavorite -> toggleFavorite()
            CustomizeEvent.Submit -> submit()
        }
    }
}
