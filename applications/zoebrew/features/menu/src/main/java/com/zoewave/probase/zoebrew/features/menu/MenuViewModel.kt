package com.zoewave.probase.zoebrew.features.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import com.zoewave.probase.zoebrew.model.CartQuote
import com.zoewave.probase.zoebrew.model.DietaryLabel
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.Product

data class MenuUiState(
    val categories: List<MenuCategoryId> = emptyList(),
    val selectedCategory: MenuCategoryId? = null,
    val products: List<Product> = emptyList(),
    val searchQuery: String = "",
    val activeDietaryFilters: Set<DietaryLabel> = emptySet(),
    val stationInterruptionNotice: String? = null,
    val locationLabel: String = "",
    val cartCount: Int = 0,
    val cartSubtotalCents: Long = 0,
    val isLoading: Boolean = true
)

sealed interface MenuEvent {
    data class SearchChanged(val query: String) : MenuEvent
    /** Null shows every category. */
    data class SelectCategory(val category: MenuCategoryId?) : MenuEvent
    data class ToggleDietaryFilter(val label: DietaryLabel) : MenuEvent
}

@HiltViewModel
class MenuViewModel @Inject constructor(
    catalog: ZoeBrewCatalogSyncRepository,
    ordering: ZoeBrewOrderingRepository,
    prefs: ZoeBrewPreferencesRepository
) : ViewModel() {
    private data class Filters(
        val query: String = "",
        val dietary: Set<DietaryLabel> = emptySet(),
        val category: MenuCategoryId? = null
    )

    private val filters = MutableStateFlow(Filters())
    private var isInitialized = false

    fun initialize(category: MenuCategoryId?) {
        if (isInitialized) return
        isInitialized = true
        filters.update { it.copy(category = category) }
    }

    private fun updateSearchQuery(query: String) = filters.update { it.copy(query = query) }
    private fun selectCategory(category: MenuCategoryId?) = filters.update { it.copy(category = category) }
    private fun toggleDietaryFilter(label: DietaryLabel) = filters.update {
        it.copy(dietary = if (label in it.dietary) it.dietary - label else it.dietary + label)
    }

    val uiState = combine(
        catalog.productsFlow,
        ordering.selectedLocationFlow,
        prefs.selectedServiceModeFlow,
        ordering.cartQuoteFlow,
        filters
    ) { products, location, savedMode, quote: CartQuote, active ->
        val mode = location?.let { if (savedMode in it.supportedServiceModes) savedMode else it.primaryFormat } ?: savedMode
        // Preview items have no real store behind them, so store rules would blank the menu.
        val offered = products.filter {
            it.isPlaceholder || location == null ||
                (location.supportsEquipment(it.requiredEquipment) && mode in it.supportedServiceModes)
        }
        val query = active.query.trim()
        MenuUiState(
            categories = offered.map { it.categoryId }.distinct().sortedBy { it.sortOrder },
            selectedCategory = active.category,
            products = offered.filter { product ->
                (active.category == null || product.categoryId == active.category) &&
                    (product.name.contains(query, ignoreCase = true) ||
                        product.shortDescription.contains(query, ignoreCase = true)) &&
                    product.baseDietaryLabels.containsAll(active.dietary)
            },
            searchQuery = active.query,
            activeDietaryFilters = active.dietary,
            stationInterruptionNotice = location?.stationInterruptionNotice,
            locationLabel = location?.let { "${it.displayName} · ${mode.displayLabel}" }.orEmpty(),
            cartCount = quote.totalItemCount,
            cartSubtotalCents = quote.subtotalCents,
            isLoading = products.isEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, MenuUiState())

    fun onEvent(event: MenuEvent) {
        when (event) {
            is MenuEvent.SearchChanged -> updateSearchQuery(event.query)
            is MenuEvent.SelectCategory -> selectCategory(event.category)
            is MenuEvent.ToggleDietaryFilter -> toggleDietaryFilter(event.label)
        }
    }
}
