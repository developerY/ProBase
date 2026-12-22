package com.zoewave.probase.kocolor.features.starterpack.ui.synchub

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.zoewave.probase.kocolor.db.entity.PackStatus
import com.zoewave.probase.kocolor.features.starterpack.data.CatalogBrand
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.PackInfo
import com.zoewave.probase.kocolor.features.starterpack.ui.SeedingState
import com.zoewave.probase.kocolor.features.starterpack.ui.StarterPackEvent
import com.zoewave.probase.kocolor.features.starterpack.ui.StarterPackUiState
import com.zoewave.probase.kocolor.model.KoColorRoute

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncHubScreen(
    uiState: StarterPackUiState,
    filter: String? = null,
    showHero: Boolean = false,
    onEvent: (StarterPackEvent) -> Unit,
    onNavigateTo: (KoColorRoute) -> Unit,
    onBack: () -> Unit
) {
    val serifFont = FontFamily.Serif
    var showWipeConfirmByPackId by remember { mutableStateOf<String?>(null) }
    var selectedInfoPack by remember { mutableStateOf<PackInfo?>(null) }

    val isClothingView = filter?.lowercase() == "clothing"
    val fashionKeywords = remember {
        listOf(
            "fashion", "top", "bottom", "skirt", "pants", "shoes", "sneakers",
            "boots", "outerwear", "active", "dress", "accessory", "bag", "hat"
        )
    }

    val cosmeticPacksAllBrands = remember(uiState.availablePacks) {
        uiState.availablePacks.filter { pack ->
            pack.id != "com.kocolor.pack.fashion.complete" &&
                !fashionKeywords.any {
                    pack.id.lowercase().contains(it) ||
                        pack.name.lowercase().contains(it) ||
                        pack.description.lowercase().contains(it)
                }
        }
    }

    val koColorVaultCount = remember(cosmeticPacksAllBrands) {
        cosmeticPacksAllBrands.count { CatalogBrand.KOCOLOR.matchesPack(it) }
    }
    val zoeNudeVaultCount = remember(cosmeticPacksAllBrands) {
        cosmeticPacksAllBrands.count { CatalogBrand.ZOE_NUDE.matchesPack(it) }
    }

    val heroPackId = if (isClothingView) {
        "com.kocolor.pack.fashion.complete"
    } else {
        uiState.selectedBrand.heroCosmeticsPackId
    }

    // --- Filter logic based on category, selected CatalogBrand, UI chip selector, and Search Query ---
    val filteredAvailablePacks = remember(
        uiState.availablePacks,
        filter,
        uiState.selectedBrand,
        uiState.selectedCategory,
        uiState.searchQuery
    ) {
        val domainFiltered = if (isClothingView) {
            uiState.availablePacks.filter { pack ->
                fashionKeywords.any {
                    pack.id.lowercase().contains(it) || pack.name.lowercase().contains(it)
                } || pack.id == "com.kocolor.pack.fashion.complete"
            }
        } else if (filter?.lowercase() == "cosmetics") {
            cosmeticPacksAllBrands.filter { uiState.selectedBrand.matchesPack(it) }
        } else {
            uiState.availablePacks.filter { uiState.selectedBrand.matchesPack(it) }
        }

        // Apply Sub-filter by UI Category Selector
        val categoryFiltered = if (uiState.selectedCategory == "ALL") {
            domainFiltered
        } else {
            val keywords = when (uiState.selectedCategory) {
                "LIPS" -> listOf("lips", "lipstick", "stain", "balm", "velvet")
                "COMPLEXION" -> listOf("complexion", "foundation", "concealer", "powder", "spray", "bb-cc", "canvas")
                "DIMENSION" -> listOf("dimension", "bronzer", "contour", "highlighter", "blush", "freckle", "petal", "starlight")
                "EYES" -> listOf("eyes", "mascara", "eyeliner", "eyebrow", "lashes", "brow")
                "PREP" -> listOf("prep", "cleanser", "toner", "serum", "spf", "moisturizer", "exfoliant", "mask")
                "HAIR" -> listOf("hair", "shampoo", "conditioner", "scalp")
                "HYGIENE" -> listOf("hygiene", "soap", "wash", "deodorant", "antiperspirant", "cotton", "bath", "body", "rituals")
                "ORAL" -> listOf("oral", "toothpaste", "mouthwash", "toothbrush", "floss")
                "FRAGRANCE" -> listOf("frag", "perfume", "cologne", "mist", "aura", "hinoki", "rituals")
                "TOOLS" -> listOf("tools", "brush", "sponge", "curler", "organizer", "spatula", "bamboo")
                "GROOMING" -> listOf("grooming", "razor", "aftershave", "beard")
                "NAILS" -> listOf("nails", "polish", "lacquer", "rituals")
                // Apparel Keywords
                "TOPS" -> listOf("top", "shirt", "blouse", "knit", "tee", "camisole", "turtleneck")
                "BOTTOMS" -> listOf("bottom", "pants", "culottes", "leggings", "jeans", "slacks", "skirt")
                "DRESSES" -> listOf("dress", "jumpsuit", "dungarees", "slip")
                "OUTERWEAR" -> listOf("outerwear", "coat", "blazer", "jacket", "vest", "duster", "puffer")
                "ACTIVEWEAR" -> listOf("active", "hoodie", "leggings", "bra", "tank", "shorts")
                "SHOES" -> listOf("shoes", "boots", "flats", "heels", "sandals", "sneakers")
                "BAGS" -> listOf("bag", "handbag", "purse", "backpack", "clutch", "tote")
                "HATS" -> listOf("hat", "cap", "beanie", "fedora", "beret", "headwear")
                "JEWELRY" -> listOf("jewelry", "ring", "necklace", "earring", "bracelet")
                "ACCESSORIES" -> listOf("accessory", "glasses", "sunglasses", "belt", "scarf", "glove")
                else -> listOf(uiState.selectedCategory.lowercase())
            }

            domainFiltered.filter { pack ->
                if (pack.id == heroPackId) return@filter true
                keywords.any { kw ->
                    pack.id.lowercase().contains(kw) ||
                        pack.name.lowercase().contains(kw) ||
                        pack.description.lowercase().contains(kw)
                }
            }
        }

        // Apply Search Filter (Final)
        if (uiState.searchQuery.isBlank()) {
            categoryFiltered
        } else {
            val q = uiState.searchQuery.lowercase()
            categoryFiltered.filter { pack ->
                pack.name.lowercase().contains(q) ||
                    pack.description.lowercase().contains(q) ||
                    pack.previewItems.any {
                        it.name.lowercase().contains(q) || it.description.lowercase().contains(q)
                    }
            }
        }
    }

    if (showWipeConfirmByPackId != null) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmByPackId = null },
            title = {
                Text(
                    androidx.compose.ui.res.stringResource(com.zoewave.probase.kocolor.features.starterpack.R.string.applications_kocolor_features_starterpack_wipe_pack_title),
                    fontFamily = serifFont,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(androidx.compose.ui.res.stringResource(com.zoewave.probase.kocolor.features.starterpack.R.string.applications_kocolor_features_starterpack_wipe_pack_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeConfirmByPackId?.let { onEvent(StarterPackEvent.OnWipePack(it)) }
                        showWipeConfirmByPackId = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.zoewave.probase.kocolor.features.starterpack.R.string.applications_kocolor_features_starterpack_wipe_data),
                        fontWeight = FontWeight.Black
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirmByPackId = null }) {
                    Text(androidx.compose.ui.res.stringResource(com.zoewave.probase.kocolor.features.starterpack.R.string.applications_kocolor_features_starterpack_cancel))
                }
            },
            shape = RoundedCornerShape(28.dp)
        )
    }

    Scaffold(
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            val hubTitle = if (isClothingView) "Explore Fashion" else "Discover Cosmetics"
            GlowSyncTopAppBar(
                title = hubTitle,
                query = uiState.searchQuery,
                onQueryChange = { onEvent(StarterPackEvent.SearchQueryChanged(it)) },
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Effortless 1-Tap Catalog Switcher (KoColor Atelier vs Zoe Nude Cosmetics)
            if (!isClothingView) {
                item {
                    CatalogBrandSwitcher(
                        selectedBrand = uiState.selectedBrand,
                        onBrandSelected = { brand ->
                            onEvent(StarterPackEvent.BrandSelected(brand))
                        },
                        koColorCount = koColorVaultCount.takeIf { it > 0 },
                        zoeNudeCount = zoeNudeVaultCount.takeIf { it > 0 },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Hero Complete Collection Card
            val heroPack = uiState.availablePacks.find { it.id == heroPackId }
            if (heroPack != null && (showHero || uiState.selectedCategory == "ALL") && uiState.searchQuery.isBlank()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        HeroPackageCard(
                            pack = heroPack,
                            status = uiState.installedPacks.find { it.packId == heroPack.id }?.status
                                ?: PackStatus.AVAILABLE,
                            onImportClick = {
                                onNavigateTo(
                                    KoColorRoute.PackPreview(
                                        packId = heroPack.id,
                                        sha256 = heroPack.sha256,
                                        publisher = heroPack.publisher,
                                        categoryFilter = filter
                                    )
                                )
                            },
                            onInfoClick = { selectedInfoPack = heroPack }
                        )
                    }
                }

                if (showHero) {
                    item {
                        val heroStatus = uiState.installedPacks.find { it.packId == heroPack.id }?.status
                            ?: PackStatus.AVAILABLE
                        val isFullPackInstalled =
                            heroStatus == PackStatus.INSTALLED || heroStatus == PackStatus.VERIFIED

                        val categoryProgress = remember(
                            isClothingView,
                            uiState.selectedBrand,
                            isFullPackInstalled,
                            uiState.ownedProductIds
                        ) {
                            when {
                                isClothingView -> buildClothingProgress(isFullPackInstalled, uiState.ownedProductIds)
                                uiState.selectedBrand == CatalogBrand.ZOE_NUDE ->
                                    buildZoeNudeCosmeticsProgress(isFullPackInstalled, uiState.ownedProductIds)
                                else -> buildKoColorCosmeticsProgress(isFullPackInstalled, uiState.ownedProductIds)
                            }
                        }

                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            CategoryProgressSection(categoryProgress = categoryProgress)
                        }
                    }
                }
            }

            // Category Filter Chips
            item {
                val categories = when {
                    isClothingView -> listOf(
                        "ALL", "TOPS", "BOTTOMS", "DRESSES", "OUTERWEAR",
                        "ACTIVEWEAR", "SHOES", "BAGS", "HATS", "JEWELRY", "ACCESSORIES"
                    )
                    uiState.selectedBrand == CatalogBrand.ZOE_NUDE -> listOf(
                        "ALL", "PREP", "COMPLEXION", "DIMENSION", "EYES", "LIPS",
                        "NAILS", "HYGIENE", "FRAGRANCE", "TOOLS"
                    )
                    else -> listOf(
                        "ALL", "LIPS", "COMPLEXION", "DIMENSION", "EYES", "PREP",
                        "HAIR", "HYGIENE", "ORAL", "FRAGRANCE", "TOOLS", "GROOMING", "NAILS"
                    )
                }

                val chipAccent = if (!isClothingView && uiState.selectedBrand == CatalogBrand.ZOE_NUDE) {
                    Color(0xFF6E5338)
                } else {
                    Color(0xFF5A3854)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = uiState.selectedCategory == cat,
                            onClick = { onEvent(StarterPackEvent.CategorySelected(cat)) },
                            label = {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (uiState.selectedCategory == cat) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipAccent.copy(alpha = 0.15f),
                                selectedLabelColor = chipAccent,
                                containerColor = Color.Transparent,
                                labelColor = Color.Gray
                            ),
                            border = null
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                }
            }

            // Section Header
            val otherPacks = filteredAvailablePacks.filter { it.id != heroPackId }
            if (otherPacks.isNotEmpty()) {
                item {
                    val sectionTitle = when {
                        isClothingView -> "The Fashion Catalog"
                        uiState.selectedBrand == CatalogBrand.ZOE_NUDE -> "Zoe Nude Cosmetics Vaults"
                        else -> "KoColor Atelier Vaults"
                    }
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = serifFont,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp)
                    )
                }

                // 2-Column Vault Grid
                items(otherPacks.chunked(2)) { rowPacks ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        rowPacks.forEach { pack ->
                            val installed = uiState.installedPacks.find { it.packId == pack.id }
                            CatalogPackageCard(
                                pack = pack,
                                status = installed?.status ?: PackStatus.AVAILABLE,
                                onImportClick = {
                                    onNavigateTo(
                                        KoColorRoute.PackPreview(
                                            packId = pack.id,
                                            sha256 = pack.sha256,
                                            publisher = pack.publisher,
                                            categoryFilter = filter
                                        )
                                    )
                                },
                                onInfoClick = { selectedInfoPack = pack },
                                isLoading = uiState.seedingState is SeedingState.Loading,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowPacks.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    selectedInfoPack?.let { pack ->
        PackageInfoDialog(
            pack = pack,
            onDismiss = { selectedInfoPack = null }
        )
    }
}

private fun buildZoeNudeCosmeticsProgress(
    isFullPackInstalled: Boolean,
    ownedProductIds: Set<String>
): List<CategoryProgressItem> {
    val znOwned = ownedProductIds.filter { it.startsWith("zn-", ignoreCase = true) }
    val prepOwned = if (isFullPackInstalled) 6 else znOwned.count { it.startsWith("zn-prep-") }
    val compOwned = if (isFullPackInstalled) 8 else znOwned.count { it.startsWith("zn-cmp-") }
    val dimOwned = if (isFullPackInstalled) 6 else znOwned.count {
        it.startsWith("zn-chk-") || it.startsWith("zn-dim-") || it == "zn-eye-042"
    }
    val eyesOwned = if (isFullPackInstalled) 6 else znOwned.count {
        it.startsWith("zn-eye-") && it != "zn-eye-042"
    }
    val lipsOwned = if (isFullPackInstalled) 6 else znOwned.count { it.startsWith("zn-lip-") }
    val ritualsOwned = if (isFullPackInstalled) 6 else znOwned.count {
        it.startsWith("zn-nail-") || it.startsWith("zn-hyg-") ||
            it.startsWith("zn-frg-") || it.startsWith("zn-tool-")
    }

    return listOf(
        CategoryProgressItem("PREP", prepOwned, 6, Color(0xFF4F6D5A)),
        CategoryProgressItem("COMP", compOwned, 8, Color(0xFFC9A97E)),
        CategoryProgressItem("DIM", dimOwned, 6, Color(0xFFC86D58)),
        CategoryProgressItem("EYES", eyesOwned, 6, Color(0xFF5C4435)),
        CategoryProgressItem("LIPS", lipsOwned, 6, Color(0xFF8C2438)),
        CategoryProgressItem("RITUAL", ritualsOwned, 6, Color(0xFF8C755E))
    )
}

private fun buildKoColorCosmeticsProgress(
    isFullPackInstalled: Boolean,
    ownedProductIds: Set<String>
): List<CategoryProgressItem> {
    val kcOwned = ownedProductIds.filterNot { it.startsWith("zn-", ignoreCase = true) }
    val ownedMap = if (isFullPackInstalled) {
        mapOf("COMP" to 27, "EYES" to 52, "NAILS" to 10, "LIPS" to 16, "PREP" to 14, "HAIR" to 13, "ORAL" to 8, "BODY" to 33)
    } else if (kcOwned.isEmpty()) {
        emptyMap()
    } else {
        mapOf(
            "COMP" to kcOwned.count { it.contains("comp", true) || it.contains("foundation", true) || it.contains("concealer", true) },
            "EYES" to kcOwned.count { it.contains("eye", true) || it.contains("brow", true) || it.contains("mascara", true) },
            "NAILS" to kcOwned.count { it.contains("nail", true) || it.contains("polish", true) },
            "LIPS" to kcOwned.count { it.contains("lip", true) },
            "PREP" to kcOwned.count { it.contains("prep", true) || it.contains("skin", true) || it.contains("balm", true) },
            "HAIR" to kcOwned.count { it.contains("hair", true) },
            "ORAL" to kcOwned.count { it.contains("oral", true) },
            "BODY" to kcOwned.count { it.contains("body", true) || it.contains("hygiene", true) || it.contains("wash", true) }
        )
    }

    return listOf(
        CategoryProgressItem("COMP", ownedMap["COMP"] ?: 0, 27, Color(0xFFD4AF37)),
        CategoryProgressItem("EYES", ownedMap["EYES"] ?: 0, 52, Color(0xFF4A2B4B)),
        CategoryProgressItem("NAILS", ownedMap["NAILS"] ?: 0, 10, Color(0xFF8B263E)),
        CategoryProgressItem("LIPS", ownedMap["LIPS"] ?: 0, 16, Color(0xFFC25975)),
        CategoryProgressItem("PREP", ownedMap["PREP"] ?: 0, 14, Color(0xFF3B5249)),
        CategoryProgressItem("HAIR", ownedMap["HAIR"] ?: 0, 13, Color(0xFF415A77)),
        CategoryProgressItem("ORAL", ownedMap["ORAL"] ?: 0, 8, Color(0xFF5C6B73)),
        CategoryProgressItem("BODY", ownedMap["BODY"] ?: 0, 33, Color(0xFF8D5B4C))
    )
}

private fun buildClothingProgress(
    isFullPackInstalled: Boolean,
    ownedProductIds: Set<String>
): List<CategoryProgressItem> {
    val ownedMap = if (isFullPackInstalled) {
        mapOf("TOPS" to 16, "BOTS" to 9, "DRESS" to 8, "OUTER" to 7, "ACTIVE" to 7, "SHOES" to 7, "BAGS" to 3, "HATS" to 2, "JEWELRY" to 3, "ACC." to 2)
    } else if (ownedProductIds.isEmpty()) {
        emptyMap()
    } else {
        mapOf(
            "TOPS" to ownedProductIds.count { it.contains("top", true) || it.contains("shirt", true) },
            "BOTS" to ownedProductIds.count { it.contains("bot", true) || it.contains("pant", true) || it.contains("trouser", true) },
            "DRESS" to ownedProductIds.count { it.contains("dress", true) || it.contains("jumpsuit", true) },
            "OUTER" to ownedProductIds.count { it.contains("outer", true) || it.contains("jacket", true) || it.contains("coat", true) },
            "ACTIVE" to ownedProductIds.count { it.contains("active", true) || it.contains("sport", true) },
            "SHOES" to ownedProductIds.count { it.contains("shoe", true) || it.contains("boot", true) || it.contains("sneaker", true) },
            "BAGS" to ownedProductIds.count { it.contains("bag", true) || it.contains("handbag", true) },
            "HATS" to ownedProductIds.count { it.contains("hat", true) || it.contains("cap", true) },
            "JEWELRY" to ownedProductIds.count { it.contains("jewelry", true) || it.contains("ring", true) || it.contains("necklace", true) },
            "ACC." to ownedProductIds.count { it.contains("accessory", true) || it.contains("belt", true) || it.contains("scarf", true) || it.contains("glasses", true) }
        )
    }

    return listOf(
        CategoryProgressItem("TOPS", ownedMap["TOPS"] ?: 0, 16, Color(0xFF3B5249)),
        CategoryProgressItem("BOTS", ownedMap["BOTS"] ?: 0, 9, Color(0xFF415A77)),
        CategoryProgressItem("DRESS", ownedMap["DRESS"] ?: 0, 8, Color(0xFF8B263E)),
        CategoryProgressItem("OUTER", ownedMap["OUTER"] ?: 0, 7, Color(0xFF8D5B4C)),
        CategoryProgressItem("ACTIVE", ownedMap["ACTIVE"] ?: 0, 7, Color(0xFFD4AF37)),
        CategoryProgressItem("SHOES", ownedMap["SHOES"] ?: 0, 7, Color(0xFF774936)),
        CategoryProgressItem("BAGS", ownedMap["BAGS"] ?: 0, 3, Color(0xFF8E24AA)),
        CategoryProgressItem("HATS", ownedMap["HATS"] ?: 0, 2, Color(0xFF009688)),
        CategoryProgressItem("JEWELRY", ownedMap["JEWELRY"] ?: 0, 3, Color(0xFFFF9800)),
        CategoryProgressItem("ACC.", ownedMap["ACC."] ?: 0, 2, Color(0xFF8B5A82))
    )
}

@Preview(showBackground = true)
@Composable
private fun SyncHubScreenPreview() {
    MaterialTheme {
        SyncHubScreen(
            uiState = StarterPackUiState(
                availablePacks = listOf(
                    PackInfo(
                        id = "com.zoenude.pack.cosmetics.complete",
                        name = "Zoe Nude Complete Collection",
                        description = "Clean, skin-first botanical pigment in zero-plastic Moso bamboo bio-resin vessels.",
                        version = 1,
                        publisher = "Zoe Nude Cosmetics",
                        packType = "CORE",
                        endpoint = "com.zoenude.pack.cosmetics.complete.kpkg",
                        itemCount = 38,
                        compressedSizeBytes = 11823,
                        uncompressedSizeBytes = 56300,
                        sha256 = "hash",
                        signature = "sig",
                        compressionAlgorithm = "zstd",
                        hashAlgorithm = "sha256",
                        hashEncoding = "hex",
                        signatureAlgorithm = "ed25519",
                        signatureEncoding = "hex",
                        packageFormatVersion = 1,
                        schemaVersion = 1,
                        encryption = "none"
                    )
                ),
                selectedBrand = CatalogBrand.ZOE_NUDE
            ),
            onEvent = {},
            onNavigateTo = {},
            onBack = {}
        )
    }
}
