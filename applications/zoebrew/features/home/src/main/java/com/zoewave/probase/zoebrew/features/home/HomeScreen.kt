package com.zoewave.probase.zoebrew.features.home

import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewPreviewSurface
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewBeverageImage
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewCircleIconButton
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewIcons
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewLocationSelectorBar
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewMintPillButton
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewWordmark
import com.zoewave.probase.zoebrew.designsystem.components.formatUsdCents
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.model.AcademyLesson
import com.zoewave.probase.zoebrew.model.CartItem
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.Product

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ZoeBrewPalette.CreamBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        HomeTopHeader(
            isGuest = uiState.isGuest,
            pointsBalance = uiState.pointsBalance,
            cartCount = uiState.cartCount,
            onPointsClick = { navTo(ZoeBrewRoute.Rewards) },
            onCartClick = { navTo(ZoeBrewRoute.CartCheckout) }
        )

        ZoeBrewLocationSelectorBar(
            locationTitle = uiState.locationName ?: if (uiState.isLoading) "Loading stores…" else "Choose a store",
            serviceMode = uiState.serviceMode,
            subtitle = uiState.locationStatusSubtitle,
            onClick = { navTo(ZoeBrewRoute.Locations) }
        )

        if (uiState.stationInterruptionNotice != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ZoeBrewPalette.WarmGold
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = ZoeBrewIcons.InfoCircle,
                        contentDescription = null,
                        tint = ZoeBrewPalette.WarmGoldText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = uiState.stationInterruptionNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZoeBrewPalette.WarmGoldText
                    )
                }
            }
        }

        if (uiState.bannerFeedback != null) {
            Surface(
                onClick = { onEvent(HomeEvent.DismissFeedback) },
                shape = RoundedCornerShape(14.dp),
                color = ZoeBrewPalette.MintPill
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = ZoeBrewIcons.CheckCircle,
                        contentDescription = null,
                        tint = ZoeBrewPalette.MintPillText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = uiState.bannerFeedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZoeBrewPalette.MintPillText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        HomeHeroCard(
            greetingOverline = uiState.greetingOverline,
            onOrderNowClick = { navTo(ZoeBrewRoute.Menu()) },
            onPickupClick = { navTo(ZoeBrewRoute.Orders) }
        )

        if (uiState.quickReorderItem != null) {
            SectionHeaderRow(
                title = "Quick Reorder",
                actionLabel = "Order History",
                onActionClick = { navTo(ZoeBrewRoute.Orders) }
            )
            QuickReorderCard(
                item = uiState.quickReorderItem,
                onReorderClick = { onEvent(HomeEvent.QuickReorder(uiState.quickReorderItem)) }
            )
        }

        if (uiState.exploreCategories.isNotEmpty()) {
            SectionHeaderRow(
                title = "Explore Our World",
                actionLabel = "Full Menu",
                onActionClick = { navTo(ZoeBrewRoute.Menu()) }
            )
            ExploreCategoryGrid(
                categories = uiState.exploreCategories,
                onCategoryClick = { navTo(ZoeBrewRoute.Menu(it)) }
            )
        }

        if (uiState.seasonalFeature != null) {
            SeasonalFeatureCard(
                product = uiState.seasonalFeature,
                onClick = { navTo(ZoeBrewRoute.CustomizeDrink(uiState.seasonalFeature.productId)) }
            )
        }

        if (uiState.featuredAcademyLesson != null) {
            AcademySpotlightCard(
                lesson = uiState.featuredAcademyLesson,
                onClick = { navTo(ZoeBrewRoute.Academy(uiState.featuredAcademyLesson.lessonId)) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun HomeTopHeader(
    isGuest: Boolean,
    pointsBalance: Int,
    cartCount: Int,
    onPointsClick: () -> Unit,
    onCartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ZoeBrewWordmark()

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onPointsClick,
                shape = RoundedCornerShape(18.dp),
                color = ZoeBrewPalette.WarmGold
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = ZoeBrewIcons.Star,
                        contentDescription = null,
                        tint = ZoeBrewPalette.WarmGoldText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isGuest) "Join Rewards" else "$pointsBalance pts",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZoeBrewPalette.WarmGoldText
                    )
                }
            }

            Box {
                ZoeBrewCircleIconButton(
                    icon = ZoeBrewIcons.ShoppingBag,
                    contentDescription = "Shopping Cart",
                    onClick = onCartClick
                )
                if (cartCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-3).dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(ZoeBrewPalette.DeepGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cartCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeroCard(
    greetingOverline: String,
    onOrderNowClick: () -> Unit,
    onPickupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ZoeBrewPalette.DeepGreen
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = greetingOverline,
                style = MaterialTheme.typography.labelSmall,
                color = ZoeBrewPalette.SageSubtext
            )
            Text(
                text = "Something\nWonderful to Sip.",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOrderNowClick,
                    modifier = Modifier
                        .weight(1.35f)
                        .defaultMinSize(minHeight = 46.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZoeBrewPalette.CreamBackground,
                        contentColor = ZoeBrewPalette.DeepGreen
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = ZoeBrewIcons.Cup,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Order Now",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onPickupClick,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, ZoeBrewPalette.SageSubtext.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = ZoeBrewIcons.QrCode,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pickup",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = ZoeBrewPalette.BotanicalText
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelMedium,
            color = ZoeBrewPalette.CoastalTeal,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onActionClick)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuickReorderCard(
    item: CartItem,
    onReorderClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ZoeBrewPalette.CardWhite,
        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZoeBrewBeverageImage(
                imageUrl = item.imageUrl,
                blurHash = item.blurHash,
                artworkPaletteKey = item.artworkPaletteKey,
                contentDescription = item.productName,
                modifier = Modifier.size(64.dp),
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZoeBrewPalette.BotanicalText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.customizationSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoeBrewPalette.MutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatUsdCents(item.unitPriceCents),
                    style = MaterialTheme.typography.labelMedium,
                    color = ZoeBrewPalette.DeepGreen,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            ZoeBrewMintPillButton(
                text = "Reorder",
                onClick = onReorderClick
            )
        }
    }
}

@Composable
private fun ExploreCategoryGrid(
    categories: List<ExploreCategoryCardItem>,
    onCategoryClick: (MenuCategoryId) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = categories.chunked(3)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { cat ->
                    Surface(
                        onClick = { onCategoryClick(cat.categoryId) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = ZoeBrewPalette.CardWhite,
                        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ZoeBrewBeverageImage(
                                imageUrl = cat.imageUrl,
                                blurHash = cat.blurHash,
                                artworkPaletteKey = cat.artworkPaletteKey,
                                contentDescription = cat.label,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(82.dp),
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.height(7.dp))
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = ZoeBrewPalette.BotanicalText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonalFeatureCard(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ZoeBrewPalette.CardWhite,
        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    ) {
        Column {
            ZoeBrewBeverageImage(
                imageUrl = product.imageUrl,
                blurHash = product.blurHash,
                artworkPaletteKey = product.artworkPaletteKey,
                contentDescription = product.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp),
                cornerRadius = 0.dp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = ZoeBrewPalette.BotanicalText
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = product.shortDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZoeBrewPalette.MutedText
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = formatUsdCents(product.basePriceCents),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ZoeBrewPalette.DeepGreen
                )
            }
        }
    }
}

@Composable
private fun AcademySpotlightCard(
    lesson: AcademyLesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ZoeBrewPalette.StoneSurface,
        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZoeBrewBeverageImage(
                imageUrl = lesson.imageUrl,
                blurHash = lesson.blurHash,
                artworkPaletteKey = lesson.artworkPaletteKey,
                contentDescription = lesson.title,
                modifier = Modifier.size(62.dp),
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ZOEBREW ACADEMY",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZoeBrewPalette.Copper
                )
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ZoeBrewPalette.BotanicalText
                )
                Text(
                    text = lesson.durationLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoeBrewPalette.MutedText
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            ZoeBrewCircleIconButton(
                icon = ZoeBrewIcons.ArrowForward,
                contentDescription = "Open Academy Guide",
                onClick = onClick
            )
        }
    }
}

// region Previews

private val previewCartItem = ZoeBrewSeedCatalog.initialSeedCartItems().first()

private val previewState = ZoeBrewSeedCatalog.buildDefaultBundle().let { bundle ->
    HomeUiState(
        greetingOverline = "GOOD MORNING",
        locationName = "Marina District Kiosk",
        serviceMode = ServiceMode.DRIVE_THROUGH,
        locationStatusSubtitle = "Open 24/7 · Est. ready in 4 min",
        exploreCategories = listOf(
            ExploreCategoryCardItem(MenuCategoryId.COFFEE, "Coffee", "", "", "coffee_amber"),
            ExploreCategoryCardItem(MenuCategoryId.MATCHA_GREEN_TEA, "Matcha", "", "", "matcha_emerald"),
            ExploreCategoryCardItem(MenuCategoryId.BOBA, "Boba Tea", "", "", "boba_caramel"),
            ExploreCategoryCardItem(MenuCategoryId.KOMBUCHA, "Kombucha", "", "", "kombucha_ruby")
        ),
        seasonalFeature = bundle.products.first { it.isSeasonalFeatured },
        featuredAcademyLesson = bundle.academyLessons.first(),
        isLoading = false
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenGuestPreview() {
    ZoeBrewTheme {
        HomeScreen(uiState = previewState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenMemberPreview() {
    ZoeBrewTheme {
        HomeScreen(
            uiState = previewState.copy(
                greetingOverline = "GOOD MORNING, ADA",
                isGuest = false,
                pointsBalance = 320,
                cartCount = 2,
                stationInterruptionNotice = "Blended smoothies temporarily paused.",
                bannerFeedback = "Added to your cart at current prices.",
                quickReorderItem = previewCartItem
            ),
            onEvent = {}, navTo = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenLoadingPreview() {
    ZoeBrewTheme {
        HomeScreen(uiState = HomeUiState(), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun HomeTopHeaderPreview() {
    ZoeBrewPreviewSurface {
        HomeTopHeader(isGuest = false, pointsBalance = 320, cartCount = 2, onPointsClick = {}, onCartClick = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun HomeHeroCardPreview() {
    ZoeBrewPreviewSurface {
        HomeHeroCard(greetingOverline = "GOOD MORNING", onOrderNowClick = {}, onPickupClick = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun SectionHeaderRowPreview() {
    ZoeBrewPreviewSurface {
        SectionHeaderRow(title = "Quick Reorder", actionLabel = "Order History", onActionClick = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun QuickReorderCardPreview() {
    ZoeBrewPreviewSurface {
        QuickReorderCard(item = previewCartItem, onReorderClick = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ExploreCategoryGridPreview() {
    ZoeBrewPreviewSurface {
        ExploreCategoryGrid(categories = previewState.exploreCategories, onCategoryClick = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun SeasonalFeatureCardPreview() {
    ZoeBrewPreviewSurface {
        previewState.seasonalFeature?.let { SeasonalFeatureCard(product = it, onClick = {}) }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun AcademySpotlightCardPreview() {
    ZoeBrewPreviewSurface {
        previewState.featuredAcademyLesson?.let { AcademySpotlightCard(lesson = it, onClick = {}) }
    }
}

// endregion
