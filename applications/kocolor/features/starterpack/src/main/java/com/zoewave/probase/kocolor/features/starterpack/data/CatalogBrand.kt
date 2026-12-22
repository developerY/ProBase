package com.zoewave.probase.kocolor.features.starterpack.data

import android.content.Context
import android.content.SharedPreferences
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.PackInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sovereign cosmetic catalog houses supported natively by KoColor.
 */
enum class CatalogBrand(
    val id: String,
    val displayName: String,
    val shortTitle: String,
    val badgeLabel: String,
    val subtitle: String,
    val tagline: String,
    val heroCosmeticsPackId: String
) {
    KOCOLOR(
        id = "KOCOLOR",
        displayName = "KoColor Atelier",
        shortTitle = "KoColor",
        badgeLabel = "CHROMATIC LAB • 173 FORMULAS",
        subtitle = "THE ART OF COLOR",
        tagline = "Enter our curated boutique where science meets aesthetics. Tailored formulas and archival silhouettes matched to your chromatic harmony.",
        heroCosmeticsPackId = "com.kocolor.pack.cosmetics.complete"
    ),
    ZOE_NUDE(
        id = "ZOE_NUDE",
        displayName = "Zoe Nude Cosmetics",
        shortTitle = "Zoe Nude",
        badgeLabel = "MOSO BAMBOO BIO-RESIN • CLEAN VEGAN",
        subtitle = "BEAUTIFULLY YOU. NATURALLY FREE.",
        tagline = "Architectural structure meets clean, skin-first botanical pigment—housed in zero-plastic Moso bamboo bio-resin vessels.",
        heroCosmeticsPackId = "com.zoenude.pack.cosmetics.complete"
    );

    fun matchesPack(pack: PackInfo): Boolean {
        val isZoeNude = isZoeNudePack(pack)
        return when (this) {
            ZOE_NUDE -> isZoeNude
            KOCOLOR -> !isZoeNude
        }
    }

    companion object {
        fun fromId(id: String?): CatalogBrand =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: KOCOLOR

        fun isZoeNudePack(pack: PackInfo): Boolean =
            pack.id.contains("zoenude", ignoreCase = true) ||
                pack.publisher.contains("Zoe Nude", ignoreCase = true)
    }
}

/**
 * Shared reactive preference store keeping the selected [CatalogBrand] synchronized
 * effortlessly across Discover Cosmetics (`SyncHubScreen`) and Boutique (`StoreScreen`).
 */
@Singleton
class CatalogBrandPreferences private constructor(
    private val prefs: SharedPreferences?
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
    )

    /** In-memory constructor for JVM unit tests without Android Context. */
    constructor(initialBrand: CatalogBrand = CatalogBrand.KOCOLOR) : this(prefs = null) {
        _selectedBrand.value = initialBrand
    }

    private val _selectedBrand = MutableStateFlow(
        CatalogBrand.fromId(prefs?.getString(KEY_SELECTED_BRAND, CatalogBrand.KOCOLOR.id))
    )
    val selectedBrand: StateFlow<CatalogBrand> = _selectedBrand.asStateFlow()

    fun selectBrand(brand: CatalogBrand) {
        _selectedBrand.value = brand
        prefs?.edit()?.putString(KEY_SELECTED_BRAND, brand.id)?.apply()
    }

    private companion object {
        const val PREFS_NAME = "kocolor_catalog_brand_prefs"
        const val KEY_SELECTED_BRAND = "selected_catalog_brand"
    }
}
