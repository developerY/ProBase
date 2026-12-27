package com.zoewave.probase.kocolor.data.usecase

import com.zoewave.probase.core.model.ritual.ClothingCategory
import com.zoewave.probase.core.model.ritual.ClothingItem
import com.zoewave.probase.core.model.ritual.Formality
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Canonical KoColor Outfit Completeness Rule:
 * A wardrobe/selection can form a complete outfit if and only if it contains:
 *   SHOES AND ( (DRESSES / ONE_PIECE) OR (TOPS AND BOTTOMS) )
 */
fun isOutfitSlotComplete(categories: Iterable<ClothingCategory>): Boolean {
    val set = categories.toSet()
    val hasShoes = ClothingCategory.SHOES in set
    val hasOnePiece = ClothingCategory.DRESSES in set
    val hasTwoPiece = (ClothingCategory.TOPS in set || ClothingCategory.ACTIVEWEAR in set) && ClothingCategory.BOTTOMS in set
    return hasShoes && (hasOnePiece || hasTwoPiece)
}

/**
 * Keeps clothes that are at least [minFormality]. If those cannot form a complete outfit, returns the
 * whole wardrobe, so a sparse or untagged wardrobe still gets styled instead of skipping the AI.
 */
fun shortlistByFormality(wardrobe: List<ClothingItem>, minFormality: Formality): List<ClothingItem> {
    val shortlist = wardrobe.filter { it.formality.rank >= minFormality.rank }
    val isComplete = isOutfitSlotComplete(shortlist.filter { !it.isHidden }.map { it.category })
    return if (isComplete) shortlist else wardrobe
}

@Singleton
class RoleGapAnalyzer @Inject constructor() {

    /**
     * Determines missing role requirements based on current anchors, occasion, and weather temperature.
     */
    fun determineRoleRequirements(
        anchors: List<ClothingItem>,
        occasion: String,
        weatherTempC: Float
    ): List<RoleRequirement> {
        val presentCategories = anchors.map { it.category }.toSet()
        val requirements = mutableListOf<RoleRequirement>()

        // 1. Tops (if no dress, top, or activewear is anchored)
        val hasDress = presentCategories.contains(ClothingCategory.DRESSES)
        val hasTop = presentCategories.contains(ClothingCategory.TOPS) || presentCategories.contains(ClothingCategory.ACTIVEWEAR)
        if (!hasDress && !hasTop) {
            requirements.add(RoleRequirement(role = ClothingCategory.TOPS.name, minCount = 1, maxCount = 2))
        }

        // 2. Bottoms (if no dress or bottom is anchored)
        val hasBottom = presentCategories.contains(ClothingCategory.BOTTOMS)
        if (!hasDress && !hasBottom) {
            requirements.add(RoleRequirement(role = ClothingCategory.BOTTOMS.name, minCount = 1, maxCount = 1))
        }

        // 3. Footwear / Shoes
        val hasShoes = presentCategories.contains(ClothingCategory.SHOES)
        if (!hasShoes) {
            requirements.add(RoleRequirement(role = ClothingCategory.SHOES.name, minCount = 1, maxCount = 1))
        }

        // 4. Outerwear (Formal occasion or cold weather)
        val isFormal = occasion.contains("Formal", ignoreCase = true) || occasion.contains("Business", ignoreCase = true)
        val isCold = weatherTempC < 15f
        val hasOuterwear = presentCategories.contains(ClothingCategory.OUTERWEAR)
        if ((isFormal || isCold) && !hasOuterwear) {
            requirements.add(RoleRequirement(role = ClothingCategory.OUTERWEAR.name, minCount = 1, maxCount = 1))
        }

        // 5. Accessories
        val hasAccessories = presentCategories.contains(ClothingCategory.ACCESSORIES)
        if (!hasAccessories) {
            requirements.add(RoleRequirement(role = ClothingCategory.ACCESSORIES.name, minCount = 0, maxCount = 2))
        }

        return requirements
    }
}
