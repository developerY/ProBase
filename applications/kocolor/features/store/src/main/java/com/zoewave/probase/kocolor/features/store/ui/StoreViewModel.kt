package com.zoewave.probase.kocolor.features.store.ui

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.core.model.ritual.ClothingCategory
import com.zoewave.probase.core.model.ritual.MacroCategory
import com.zoewave.probase.core.model.ritual.MicroCategory
import com.zoewave.probase.kocolor.db.dao.ClothingDao
import com.zoewave.probase.kocolor.db.dao.CosmeticDao
import com.zoewave.probase.kocolor.db.entity.ClothingItemEntity
import com.zoewave.probase.kocolor.db.entity.CosmeticItemEntity
import com.zoewave.probase.kocolor.features.starterpack.data.CatalogBrand
import com.zoewave.probase.kocolor.features.starterpack.data.CatalogBrandPreferences
import com.zoewave.probase.kocolor.features.starterpack.data.StarterPackRepository
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.ClothingItemDto
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.CosmeticItemDto
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.PackInfo
import com.zoewave.probase.kocolor.features.starterpack.data.repository.PackSyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoreViewModel @Inject constructor(
    private val starterPackRepository: StarterPackRepository,
    private val packSyncRepository: PackSyncRepository,
    private val cosmeticDao: CosmeticDao,
    private val clothingDao: ClothingDao,
    private val brandPreferences: CatalogBrandPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(StoreUiState(selectedBrand = brandPreferences.selectedBrand.value))
    val uiState: StateFlow<StoreUiState> = _uiState.asStateFlow()

    private var cachedPacks: List<PackInfo> = emptyList()
    private val cosmeticItemsByBrand = mutableMapOf<CatalogBrand, List<StoreProductItem>>()

    init {
        observeBrandSelection()
        fetchStoreInventory()
    }

    private fun observeBrandSelection() {
        viewModelScope.launch {
            brandPreferences.selectedBrand.collectLatest { brand ->
                _uiState.value = _uiState.value.copy(selectedBrand = brand)
                if (cachedPacks.isNotEmpty()) {
                    loadCosmeticsForBrand(brand)
                }
            }
        }
    }

    private fun isFashionPack(pack: PackInfo): Boolean {
        val idLower = pack.id.lowercase()
        val nameLower = pack.name.lowercase()
        return pack.id == "com.kocolor.pack.fashion.complete" ||
            listOf("fashion", "tops", "shirts", "bottoms", "pants", "shoes", "dresses", "outerwear", "activewear")
                .any { idLower.contains(it) || nameLower.contains(it) }
    }

    private fun fetchStoreInventory() {
        viewModelScope.launch {
            try {
                val envelope = starterPackRepository.getManifest()
                val manifest = envelope.data
                cachedPacks = manifest.packs

                val allCosmeticPacks = manifest.packs.filterNot { isFashionPack(it) }
                val fashionPacks = manifest.packs.filter { isFashionPack(it) && it.id != "com.kocolor.pack.fashion.complete" }

                val koColorVaultCount = allCosmeticPacks.count { CatalogBrand.KOCOLOR.matchesPack(it) }
                val zoeNudeVaultCount = allCosmeticPacks.count { CatalogBrand.ZOE_NUDE.matchesPack(it) }

                // If offline and only Zoe Nude packs are available, automatically switch to Zoe Nude
                if (koColorVaultCount == 0 && zoeNudeVaultCount > 0 && brandPreferences.selectedBrand.value == CatalogBrand.KOCOLOR) {
                    brandPreferences.selectBrand(CatalogBrand.ZOE_NUDE)
                }

                val completeFashionPack = manifest.packs.find { it.id == "com.kocolor.pack.fashion.complete" }
                val realFashion = try {
                    if (completeFashionPack != null) {
                        val items = starterPackRepository.getPackItems(completeFashionPack.id)
                        items.filterIsInstance<ClothingItemDto>().shuffled().take(8).map { dto ->
                            val rawPrice = dto.price ?: 215.0
                            StoreProductItem(
                                id = dto.id,
                                packId = completeFashionPack.id,
                                brand = dto.brand,
                                title = dto.name,
                                subtitle = dto.notes ?: "${dto.brand} Atelier",
                                category = dto.macroCategory.uppercase(),
                                microCategory = dto.microCategory.uppercase(),
                                colorHex = dto.colorHex,
                                price = "$${rawPrice.toInt()}",
                                numericPrice = rawPrice,
                                detailTag = dto.material ?: "Archival Cut",
                                badge = "Warm Tone",
                                shadeName = dto.shadeName?.uppercase(),
                                shadeColor = try { Color(android.graphics.Color.parseColor(dto.colorHex)) } catch (_: Exception) { null },
                                imageModel = dto.imageUrl.ifBlank { dto.thumbnailUrl },
                                isAdded = _uiState.value.cartItems.any { it.id == dto.id },
                                isFavorite = _uiState.value.favoriteItemIds.contains(dto.id)
                            )
                        }
                    } else emptyList()
                } catch (_: Exception) {
                    emptyList()
                }

                _uiState.value = _uiState.value.copy(
                    koColorVaultCount = koColorVaultCount,
                    zoeNudeVaultCount = zoeNudeVaultCount,
                    fashionPacks = fashionPacks,
                    realFashionItems = realFashion
                )

                loadCosmeticsForBrand(_uiState.value.selectedBrand)
            } catch (_: Exception) {
                // Handled gracefully
            }
        }
    }

    private suspend fun loadCosmeticsForBrand(brand: CatalogBrand) {
        val brandPacks = cachedPacks.filter { !isFashionPack(it) && brand.matchesPack(it) }
        val heroPack = cachedPacks.find { it.id == brand.heroCosmeticsPackId } ?: brandPacks.firstOrNull()
        val totalItems = heroPack?.itemCount ?: brandPacks.sumOf { it.itemCount }

        val baseItems = cosmeticItemsByBrand.getOrPut(brand) {
            try {
                if (heroPack != null) {
                    val items = starterPackRepository.getPackItems(heroPack.id)
                    val cosmetics = items.filterIsInstance<CosmeticItemDto>()
                    val curated = if (brand == CatalogBrand.ZOE_NUDE) {
                        // Curate iconic Zoe Nude signature pieces first so users immediately see the variety
                        val signatureIds = listOf(
                            "zn-cmp-104", "zn-chk-021", "zn-lip-001", "zn-lip-002",
                            "zn-eye-042", "zn-eye-011", "zn-prep-003", "zn-frg-001"
                        )
                        val signatureFirst = signatureIds.mapNotNull { id -> cosmetics.find { it.id == id } }
                        (signatureFirst + cosmetics.filterNot { it.id in signatureIds }).take(10)
                    } else {
                        cosmetics.shuffled().take(10)
                    }
                    curated.map { dto ->
                        val rawPrice = dto.price ?: 36.0
                        StoreProductItem(
                            id = dto.id,
                            packId = heroPack.id,
                            brand = dto.brand,
                            title = dto.name,
                            subtitle = dto.notes ?: "${dto.brand} Formula",
                            category = dto.macroCategory.uppercase(),
                            microCategory = dto.microCategory.uppercase(),
                            colorHex = dto.colorHex,
                            price = "$${rawPrice.toInt()}",
                            numericPrice = rawPrice,
                            detailTag = dto.volume ?: "30ml",
                            badge = if (brand == CatalogBrand.ZOE_NUDE) "Bamboo Clean" else "98% Harmony",
                            shadeName = dto.shadeName?.uppercase() ?: "SIGNATURE SHADE",
                            shadeColor = try { Color(android.graphics.Color.parseColor(dto.colorHex)) } catch (_: Exception) { Color(0xFFD4AF37) },
                            imageModel = dto.imageUrl.ifBlank { dto.thumbnailUrl }
                        )
                    }
                } else emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }

        val cartIds = _uiState.value.cartItems.map { it.id }.toSet()
        val favIds = _uiState.value.favoriteItemIds
        val syncedItems = baseItems.map { item ->
            item.copy(
                isAdded = item.id in cartIds,
                isFavorite = item.id in favIds
            )
        }

        _uiState.value = _uiState.value.copy(
            selectedBrand = brand,
            cosmeticsPacks = brandPacks.filter { it.id != brand.heroCosmeticsPackId },
            totalCosmeticsItemCount = if (totalItems > 0) totalItems else if (brand == CatalogBrand.ZOE_NUDE) 38 else 173,
            realCosmeticItems = syncedItems
        )
    }

    fun onEvent(event: StoreEvent) {
        when (event) {
            StoreEvent.ToggleExpansion -> {
                _uiState.value = _uiState.value.copy(isExpanded = !_uiState.value.isExpanded)
            }
            is StoreEvent.SelectCatalogBrand -> {
                brandPreferences.selectBrand(event.brand)
            }
            is StoreEvent.AddProductToInventory -> {
                val allProducts = _uiState.value.realCosmeticItems + _uiState.value.realFashionItems
                val productToAdd = allProducts.find { it.id == event.itemId }
                val currentCart = _uiState.value.cartItems
                val updatedCart = if (productToAdd != null && !currentCart.any { it.id == event.itemId }) {
                    currentCart + productToAdd.copy(isAdded = true)
                } else currentCart

                val updatedCosmetics = _uiState.value.realCosmeticItems.map {
                    if (it.id == event.itemId) it.copy(isAdded = true) else it
                }
                val updatedFashion = _uiState.value.realFashionItems.map {
                    if (it.id == event.itemId) it.copy(isAdded = true) else it
                }

                _uiState.value = _uiState.value.copy(
                    cartItems = updatedCart,
                    realCosmeticItems = updatedCosmetics,
                    realFashionItems = updatedFashion
                )
            }
            is StoreEvent.RemoveFromCart -> {
                val updatedCart = _uiState.value.cartItems.filterNot { it.id == event.itemId }
                val updatedCosmetics = _uiState.value.realCosmeticItems.map {
                    if (it.id == event.itemId) it.copy(isAdded = false) else it
                }
                val updatedFashion = _uiState.value.realFashionItems.map {
                    if (it.id == event.itemId) it.copy(isAdded = false) else it
                }
                _uiState.value = _uiState.value.copy(
                    cartItems = updatedCart,
                    realCosmeticItems = updatedCosmetics,
                    realFashionItems = updatedFashion
                )
            }
            is StoreEvent.ToggleFavorite -> {
                val currentFavs = _uiState.value.favoriteItemIds
                val newFavs = if (currentFavs.contains(event.itemId)) currentFavs - event.itemId else currentFavs + event.itemId
                val updatedCosmetics = _uiState.value.realCosmeticItems.map {
                    if (it.id == event.itemId) it.copy(isFavorite = newFavs.contains(it.id)) else it
                }
                val updatedFashion = _uiState.value.realFashionItems.map {
                    if (it.id == event.itemId) it.copy(isFavorite = newFavs.contains(it.id)) else it
                }
                _uiState.value = _uiState.value.copy(
                    favoriteItemIds = newFavs,
                    realCosmeticItems = updatedCosmetics,
                    realFashionItems = updatedFashion
                )
            }
            StoreEvent.OpenCart -> {
                _uiState.value = _uiState.value.copy(isCartOpen = true)
            }
            StoreEvent.CloseCart -> {
                _uiState.value = _uiState.value.copy(isCartOpen = false)
            }
            StoreEvent.CheckoutCart -> {
                viewModelScope.launch {
                    val currentCart = _uiState.value.cartItems
                    val manifest = try { starterPackRepository.getManifest().data } catch (_: Exception) { null }

                    currentCart.forEach { item ->
                        val pack = manifest?.packs?.find { it.id == item.id }
                        if (pack != null) {
                            packSyncRepository.ingestPack(pack)
                        } else {
                            if (item.category in listOf("OUTERWEAR", "TOPS", "BOTTOMS", "DRESSES", "SHOES", "ACTIVEWEAR", "APPAREL", "FASHION")) {
                                val categoryEnum = try {
                                    ClothingCategory.valueOf(item.category)
                                } catch (_: Exception) {
                                    ClothingCategory.TOPS
                                }
                                clothingDao.insertClothing(
                                    ClothingItemEntity(
                                        remoteId = item.id,
                                        name = item.title,
                                        brand = item.brand.ifBlank { "KoColor Atelier" },
                                        category = categoryEnum,
                                        colorHex = item.colorHex ?: "#D4AF37",
                                        price = item.numericPrice,
                                        imageUrl = item.imageModel?.toString(),
                                        notes = item.subtitle,
                                        timestamp = System.currentTimeMillis()
                                    )
                                )
                            } else {
                                val macroEnum = try {
                                    MacroCategory.valueOf(item.category)
                                } catch (_: Exception) {
                                    MacroCategory.COMPLEXION
                                }
                                val microEnum = item.microCategory?.let {
                                    try { MicroCategory.valueOf(it) } catch (_: Exception) { null }
                                } ?: MicroCategory.FOUNDATION
                                cosmeticDao.insertCosmetic(
                                    CosmeticItemEntity(
                                        remoteId = item.id,
                                        name = item.title,
                                        brand = item.brand.ifBlank { "KoColor" },
                                        macroCategory = macroEnum,
                                        microCategory = microEnum,
                                        colorHex = item.colorHex ?: "#D4AF37",
                                        shadeName = item.shadeName,
                                        price = item.numericPrice,
                                        imageUrl = item.imageModel?.toString(),
                                        notes = item.subtitle,
                                        timestamp = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    }

                    _uiState.value = _uiState.value.copy(
                        cartItems = emptyList(),
                        isCartOpen = false,
                        isCheckoutSuccess = true
                    )
                }
            }
            StoreEvent.ClearCheckoutSuccess -> {
                _uiState.value = _uiState.value.copy(isCheckoutSuccess = false)
            }
            StoreEvent.EnterStore -> {
                val initialUrls = _uiState.value.realCosmeticItems.take(6).map { it.imageModel } +
                    _uiState.value.realFashionItems.take(6).map { it.imageModel }
                starterPackRepository.prefetchUrls(initialUrls.filterIsInstance<String>())
            }
        }
    }
}
