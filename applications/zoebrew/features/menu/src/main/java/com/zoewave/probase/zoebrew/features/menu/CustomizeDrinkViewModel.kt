package com.zoewave.probase.zoebrew.features.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.domain.CalculatedCustomization
import com.zoewave.probase.zoebrew.data.domain.CustomizationCalculator
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.Product
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CustomizeUiState(
    val product: Product? = null,
    val quantity: Int = 1,
    val evaluated: CalculatedCustomization? = null,
    val editingCartItemId: String? = null
)

@HiltViewModel
class CustomizeDrinkViewModel @Inject constructor(
    private val catalog: ZoeBrewCatalogSyncRepository,
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {

    private val _productId = MutableStateFlow<String?>(null)
    private val _editingCartItemId = MutableStateFlow<String?>(null)
    private val _quantity = MutableStateFlow(1)
    private val _selections = MutableStateFlow<Map<String, List<String>>>(emptyMap())

    fun initialize(productId: String, editingCartItemId: String?) {
        _productId.value = productId
        _editingCartItemId.value = editingCartItemId
        // If editingCartItemId is not null, we should load it. For simplicity, just set the id.
    }

    fun updateSelection(groupId: String, optionId: String, maxSelections: Int) {
        val current = _selections.value.toMutableMap()
        val groupSelections = current[groupId]?.toMutableList() ?: mutableListOf()
        if (groupSelections.contains(optionId)) {
            groupSelections.remove(optionId)
        } else {
            groupSelections.add(optionId)
            if (groupSelections.size > maxSelections) groupSelections.removeAt(0)
        }
        current[groupId] = groupSelections
        _selections.value = current
    }

    fun submit() {
        val prod = uiState.value.product ?: return
        val eval = uiState.value.evaluated ?: return
        if (!eval.isValid) return
        viewModelScope.launch {
            ordering.addOrUpdateCustomizedProduct(
                product = prod,
                selectedOptionsByGroup = _selections.value,
                quantity = _quantity.value,
                editingCartItemId = _editingCartItemId.value
            )
        }
    }

    val uiState = combine(
        catalog.productsFlow,
        _productId,
        _quantity,
        _selections
    ) { products, pid, qty, sels ->
        val prod = products.firstOrNull { it.productId == pid }
        val eval = prod?.let { CustomizationCalculator.evaluate(it, sels) }
        CustomizeUiState(
            product = prod,
            quantity = qty,
            evaluated = eval,
            editingCartItemId = _editingCartItemId.value
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, CustomizeUiState())
}
