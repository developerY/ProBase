package com.zoewave.probase.kocolor.data.usecase

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.core.model.ritual.ClothingCategory
import com.zoewave.probase.core.model.ritual.ClothingItem
import com.zoewave.probase.core.model.ritual.Formality
import org.junit.Test

class ShortlistByFormalityTest {

    private fun item(id: Long, category: ClothingCategory, formality: Formality, isHidden: Boolean = false) =
        ClothingItem(
            internalId = id, name = "Item $id", category = category,
            formality = formality, colorHex = "#FFFFFF", isHidden = isHidden
        )

    private fun outfit(firstId: Long, formality: Formality) = listOf(
        item(firstId, ClothingCategory.DRESSES, formality),
        item(firstId + 1, ClothingCategory.SHOES, formality)
    )

    @Test
    fun comparesByRankNotAlphabetically() {
        val casual = outfit(1, Formality.CASUAL)
        val formal = outfit(3, Formality.FORMAL)

        assertThat(shortlistByFormality(casual + formal, Formality.LOUNGE)).isEqualTo(casual + formal)
        // "FORMAL" sorts before "PROFESSIONAL" alphabetically, but outranks it.
        assertThat(shortlistByFormality(casual + formal, Formality.PROFESSIONAL)).isEqualTo(formal)
    }

    @Test
    fun usesWholeWardrobeWhenNothingIsDressyEnough() {
        val casual = outfit(1, Formality.CASUAL)
        assertThat(shortlistByFormality(casual, Formality.FORMAL)).isEqualTo(casual)
    }

    @Test
    fun usesWholeWardrobeWhenTheMatchesAreNotACompleteOutfit() {
        val wardrobe = outfit(1, Formality.CASUAL) + item(3, ClothingCategory.DRESSES, Formality.GALA)
        assertThat(shortlistByFormality(wardrobe, Formality.FORMAL)).isEqualTo(wardrobe)
    }

    @Test
    fun hiddenItemsDoNotCompleteAnOutfit() {
        val wardrobe = outfit(1, Formality.CASUAL) +
            item(3, ClothingCategory.DRESSES, Formality.FORMAL) +
            item(4, ClothingCategory.SHOES, Formality.FORMAL, isHidden = true)
        assertThat(shortlistByFormality(wardrobe, Formality.FORMAL)).isEqualTo(wardrobe)
    }
}
