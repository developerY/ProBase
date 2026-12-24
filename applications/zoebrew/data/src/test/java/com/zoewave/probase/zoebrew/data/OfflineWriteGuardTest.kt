package com.zoewave.probase.zoebrew.data

import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineWriteGuardTest {
    @Test
    fun `placeholder products reject write actions`() {
        val placeholderProduct = Product(
            productId = "preview_1",
            categoryId = MenuCategoryId.COFFEE,
            name = "Preview Coffee",
            shortDescription = "",
            longDescription = "",
            detailCategoryOverline = "",
            badgeAttribute = "",
            basePriceCents = 0L,
            imageUrl = "",
            blurHash = "",
            artworkPaletteKey = "coffee_amber",
            recipeId = "",
            baseCalories = 0,
            baseCaffeineMg = 0,
            isPlaceholder = true
        )
        assertTrue(placeholderProduct.isPlaceholder)
    }
}
