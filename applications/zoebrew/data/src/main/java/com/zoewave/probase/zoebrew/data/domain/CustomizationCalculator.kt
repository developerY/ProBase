package com.zoewave.probase.zoebrew.data.domain

import com.zoewave.probase.zoebrew.model.AllergenFlag
import com.zoewave.probase.zoebrew.model.DietaryLabel
import com.zoewave.probase.zoebrew.model.ModifierOption
import com.zoewave.probase.zoebrew.model.Product

data class CalculatedCustomization(
    val selectedOptionsByGroup: Map<String, List<String>>,
    val unitPriceCents: Long,
    val estimatedCalories: Int,
    val estimatedCaffeineMg: Int,
    val selectedSizeLabel: String,
    val summaryText: String,
    val allergens: List<AllergenFlag>,
    val dietaryLabels: List<DietaryLabel>,
    val isValid: Boolean,
    val groupErrors: Map<String, String> = emptyMap()
)

/**
 * Deterministic customization engine that evaluates a [Product]'s modifier schema,
 * enforces min/max group selection rules, and computes live price, estimated calories,
 * caffeine, allergens, and dietary updates (Specification §5.4 & §7.1–7.3).
 */
object CustomizationCalculator {

    fun defaultSelections(product: Product): Map<String, List<String>> =
        product.modifierGroups.associate { group ->
            val defaults = group.options.filter { it.isDefault }.map { it.optionId }
            val resolved = if (defaults.isEmpty() && group.isRequired) {
                listOfNotNull(group.options.firstOrNull()?.optionId)
            } else {
                defaults
            }
            group.groupId to resolved
        }

    fun evaluate(
        product: Product,
        rawSelections: Map<String, List<String>>
    ): CalculatedCustomization {
        val normalized = LinkedHashMap<String, List<String>>()
        val chosenOptions = mutableListOf<ModifierOption>()
        val summaryParts = mutableListOf<String>()
        var selectedSizeLabel = "16 oz"
        var allGroupsValid = true
        val groupErrors = mutableMapOf<String, String>()

        for (group in product.modifierGroups) {
            val validOptionIds = group.options.map { it.optionId }.toSet()
            val chosenIds = rawSelections[group.groupId]
                .orEmpty()
                .filter { it in validOptionIds }
                .distinct()

            normalized[group.groupId] = chosenIds
            if (group.isRequired && chosenIds.size < group.minSelections) {
                allGroupsValid = false
                groupErrors[group.groupId] = "Please select at least ${group.minSelections} option(s)."
            } else if (chosenIds.size > group.maxSelections) {
                allGroupsValid = false
                groupErrors[group.groupId] = "Please select no more than ${group.maxSelections} option(s)."
            }

            val groupSelectedOptions = group.options.filter { it.optionId in chosenIds }
            chosenOptions.addAll(groupSelectedOptions)

            if (group.groupId == "size") {
                groupSelectedOptions.firstOrNull()?.let {
                    selectedSizeLabel = it.label
                }
            }

            groupSelectedOptions.forEach { option ->
                val displayPart = when (group.groupId) {
                    "sweetness" -> "${option.label} Sweet"
                    else -> option.label
                }
                summaryParts.add(displayPart)
            }
        }

        val unitPriceCents = (product.basePriceCents + chosenOptions.sumOf { it.priceDeltaCents })
            .coerceAtLeast(0L)
        val estimatedCalories = (product.baseCalories + chosenOptions.sumOf { it.calorieDelta })
            .coerceAtLeast(0)
        val estimatedCaffeineMg = (product.baseCaffeineMg + chosenOptions.sumOf { it.caffeineDeltaMg })
            .coerceAtLeast(0)

        val removesBaseDairy = chosenOptions.any { it.removesDairy }
        val activeAllergens = buildSet {
            product.baseAllergens.forEach { flag ->
                if (!(flag == AllergenFlag.MILK && removesBaseDairy)) {
                    add(flag)
                }
            }
            chosenOptions.forEach { option ->
                addAll(option.contributedAllergens)
            }
        }.toList()

        val activeDietary = buildSet {
            add(DietaryLabel.NON_ALCOHOLIC_100)
            addAll(product.baseDietaryLabels)
            if (AllergenFlag.MILK in activeAllergens) {
                remove(DietaryLabel.DAIRY_FREE)
                remove(DietaryLabel.VEGAN)
            } else {
                add(DietaryLabel.DAIRY_FREE)
            }
            if (AllergenFlag.WHEAT_GLUTEN in activeAllergens) {
                remove(DietaryLabel.GLUTEN_FREE)
            }
            if (estimatedCaffeineMg == 0) {
                add(DietaryLabel.CAFFEINE_FREE)
            } else {
                remove(DietaryLabel.CAFFEINE_FREE)
            }
        }.toList()

        val summary = if (summaryParts.isEmpty()) {
            "House Signature Recipe"
        } else {
            summaryParts.joinToString(" · ")
        }

        return CalculatedCustomization(
            selectedOptionsByGroup = normalized,
            unitPriceCents = unitPriceCents,
            estimatedCalories = estimatedCalories,
            estimatedCaffeineMg = estimatedCaffeineMg,
            selectedSizeLabel = selectedSizeLabel,
            summaryText = summary,
            allergens = activeAllergens,
            dietaryLabels = activeDietary,
            isValid = allGroupsValid,
            groupErrors = groupErrors
        )
    }
}
