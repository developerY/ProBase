package com.zoewave.probase.zoebrew.model

import kotlinx.serialization.Serializable

/**
 * Stable category taxonomy aligned with the 100 Signature Recipes collection (Spec §4.2 & §6.1).
 */
@Serializable
enum class MenuCategoryId(
    val id: String,
    val displayTitle: String,
    val shortChipLabel: String,
    val overlineLabel: String,
    val sortOrder: Int
) {
    COFFEE("coffee", "Creative Coffee", "Coffee", "CREATIVE COFFEE", 1),
    MATCHA_GREEN_TEA("matcha_green_tea", "Matcha & Specialty Green Tea", "Matcha", "MATCHA & GREEN TEA", 2),
    BOBA("boba", "Boba Tea", "Boba", "BOBA TEA", 3),
    KOMBUCHA("kombucha", "Kombucha", "Kombucha", "KOMBUCHA", 4),
    BOTANICAL_FLORAL("botanical_floral", "Botanical & Floral Drinks", "Botanical", "BOTANICAL & FLORAL", 5),
    MOCKTAILS("mocktails", "Mocktails", "Mocktails", "ZERO-PROOF MOCKTAIL", 6),
    SMOOTHIES("smoothies", "Smoothies", "Smoothies", "CRAFT SMOOTHIE", 7),
    LEMONADES_REFRESHERS("lemonades_refreshers", "Lemonades & Sparkling Refreshers", "Refreshers", "SPARKLING REFRESHER", 8),
    SEASONAL_SIGNATURES("seasonal_signatures", "Seasonal Signature Creations", "Seasonal", "SEASONAL SIGNATURE", 9),
    PASTRIES_LIGHT_BITES("pastries_light_bites", "Premium Pastries & Light Bites", "Pastries", "ARTISAN PASTRY", 10);

    companion object {
        fun fromId(raw: String): MenuCategoryId =
            entries.firstOrNull { it.id == raw || it.name.equals(raw, ignoreCase = true) } ?: COFFEE
    }
}

@Serializable
enum class AllergenFlag(val label: String) {
    MILK("Contains Milk"),
    TREE_NUTS("Contains Tree Nuts"),
    PEANUTS("Contains Peanuts"),
    SESAME("Contains Sesame"),
    SOY("Contains Soy"),
    WHEAT_GLUTEN("Contains Wheat/Gluten"),
    EGG("Contains Egg")
}

@Serializable
enum class DietaryLabel(val label: String) {
    DAIRY_FREE("Dairy-Free"),
    VEGAN("Vegan"),
    CAFFEINE_FREE("Caffeine-Free"),
    GLUTEN_FREE("Gluten-Free"),
    NON_ALCOHOLIC_100("100% Non-Alcoholic")
}

@Serializable
enum class NutritionDataStatus {
    ESTIMATE,
    VALIDATED,
    NOT_AVAILABLE
}

@Serializable
enum class ModifierGroupStyle {
    CARD_GRID,
    SEGMENTED_TWO,
    PILL_ROW,
    ADDON_LIST
}

@Serializable
data class ModifierOption(
    val optionId: String,
    val label: String,
    val subtitle: String? = null,
    val priceDeltaCents: Long = 0L,
    val calorieDelta: Int = 0,
    val caffeineDeltaMg: Int = 0,
    val contributedAllergens: List<AllergenFlag> = emptyList(),
    val removesDairy: Boolean = false,
    val isDefault: Boolean = false
)

@Serializable
data class ModifierGroup(
    val groupId: String,
    val title: String,
    val isRequired: Boolean,
    val minSelections: Int,
    val maxSelections: Int,
    val style: ModifierGroupStyle,
    val options: List<ModifierOption>
)

@Serializable
data class Product(
    val productId: String,
    val categoryId: MenuCategoryId,
    val name: String,
    val shortDescription: String,
    val longDescription: String,
    val detailCategoryOverline: String,
    val badgeAttribute: String,
    val basePriceCents: Long,
    val imageUrl: String,
    val imageAltText: String = name,
    val blurHash: String,
    val artworkPaletteKey: String,
    val recipeId: String,
    val recipeVersion: Int = 1,
    val baseCalories: Int,
    val baseCaffeineMg: Int,
    val nutritionStatus: NutritionDataStatus = NutritionDataStatus.ESTIMATE,
    val baseAllergens: List<AllergenFlag> = emptyList(),
    val baseDietaryLabels: List<DietaryLabel> = listOf(DietaryLabel.NON_ALCOHOLIC_100),
    val requiredEquipment: List<EquipmentCapability> = emptyList(),
    val supportedServiceModes: List<ServiceMode> = ServiceMode.entries,
    val modifierGroups: List<ModifierGroup> = emptyList(),
    val academyLessonId: String? = null,
    val isSeasonalFeatured: Boolean = false,
    val isExploreCategoryHero: Boolean = false,
    val isSoldOut: Boolean = false,
    val isPlaceholder: Boolean = false
)
