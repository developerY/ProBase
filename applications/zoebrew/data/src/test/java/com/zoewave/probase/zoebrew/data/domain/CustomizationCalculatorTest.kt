package com.zoewave.probase.zoebrew.data.domain

import com.zoewave.probase.zoebrew.model.AllergenFlag
import com.zoewave.probase.zoebrew.model.DietaryLabel
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.ModifierGroup
import com.zoewave.probase.zoebrew.model.ModifierGroupStyle
import com.zoewave.probase.zoebrew.model.ModifierOption
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.model.ServiceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationCalculatorTest {

    private val sampleProduct = Product(
        productId = "prod_1",
        categoryId = MenuCategoryId.COFFEE,
        detailCategoryOverline = "Coffee",
        badgeAttribute = "",
        blurHash = "",
        artworkPaletteKey = "",
        recipeId = "recipe",

        name = "Test Coffee",
        shortDescription = "",
        longDescription = "",
        imageUrl = "",
        basePriceCents = 300,
        baseCalories = 50,
        baseCaffeineMg = 100,
        baseAllergens = listOf(AllergenFlag.MILK),
        baseDietaryLabels = listOf(),
        supportedServiceModes = listOf(ServiceMode.WALK_UP_KIOSK),
        requiredEquipment = listOf(),
        modifierGroups = listOf(
            ModifierGroup(
                groupId = "size",
                title = "Size",
                isRequired = true,
                minSelections = 1,
                maxSelections = 1,
                style = ModifierGroupStyle.SEGMENTED_TWO,
                options = listOf(
                    ModifierOption(optionId="small", label="Small", priceDeltaCents=0, calorieDelta=0, caffeineDeltaMg=0, removesDairy=false, isDefault=false, contributedAllergens=listOf()),
                    ModifierOption(optionId="large", label="Large", priceDeltaCents=100, calorieDelta=50, caffeineDeltaMg=50, removesDairy=false, isDefault=false, contributedAllergens=listOf())
                )
            ),
            ModifierGroup(
                groupId = "milk",
                title = "Milk",
                isRequired = false,
                minSelections = 0,
                maxSelections = 1,
                style = ModifierGroupStyle.CARD_GRID,
                options = listOf(
                    ModifierOption(optionId="oat", label="Oat Milk", priceDeltaCents=50, calorieDelta=-10, caffeineDeltaMg=0, removesDairy=true, isDefault=false, contributedAllergens=listOf()),
                    ModifierOption(optionId="almond", label="Almond Milk", priceDeltaCents=50, calorieDelta=-20, caffeineDeltaMg=0, removesDairy=true, isDefault=false, contributedAllergens=listOf(AllergenFlag.TREE_NUTS))
                )
            )
        )
    )

    @Test
    fun `default selections evaluate as valid`() {
        val eval = CustomizationCalculator.evaluate(sampleProduct, mapOf("size" to listOf("small")))
        assertTrue(eval.isValid)
        assertEquals(300, eval.unitPriceCents)
    }

    @Test
    fun `missing required group returns isValid == false`() {
        val eval = CustomizationCalculator.evaluate(sampleProduct, mapOf())
        assertFalse(eval.isValid)
        assertTrue(eval.groupErrors.containsKey("size"))
    }

    @Test
    fun `over-max selection returns isValid == false`() {
        val eval = CustomizationCalculator.evaluate(sampleProduct, mapOf("size" to listOf("small", "large")))
        assertFalse(eval.isValid)
        assertTrue(eval.groupErrors.containsKey("size"))
    }

    @Test
    fun `price calorie and caffeine deltas sum accurately`() {
        val eval = CustomizationCalculator.evaluate(sampleProduct, mapOf("size" to listOf("large"), "milk" to listOf("oat")))
        assertTrue(eval.isValid)
        assertEquals(300 + 100 + 50, eval.unitPriceCents)
        assertEquals(50 + 50 - 10, eval.estimatedCalories)
        assertEquals(100 + 50, eval.estimatedCaffeineMg)
    }

    @Test
    fun `allergen add remove works`() {
        // Swapping to oat milk removes dairy
        val evalOat = CustomizationCalculator.evaluate(sampleProduct, mapOf("size" to listOf("small"), "milk" to listOf("oat")))
        assertFalse(AllergenFlag.MILK in evalOat.allergens)

        // Swapping to almond milk adds tree nuts
        val evalAlmond = CustomizationCalculator.evaluate(sampleProduct, mapOf("size" to listOf("small"), "milk" to listOf("almond")))
        assertTrue(AllergenFlag.TREE_NUTS in evalAlmond.allergens)
        assertFalse(AllergenFlag.MILK in evalAlmond.allergens)
    }

    @Test
    fun `dietary labels recompute accurately`() {
        val evalOat = CustomizationCalculator.evaluate(sampleProduct, mapOf("size" to listOf("small"), "milk" to listOf("oat")))
        assertTrue(DietaryLabel.DAIRY_FREE in evalOat.dietaryLabels)
    }
}
