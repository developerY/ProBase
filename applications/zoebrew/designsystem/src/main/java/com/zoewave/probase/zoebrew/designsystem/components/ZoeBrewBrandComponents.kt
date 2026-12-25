package com.zoewave.probase.zoebrew.designsystem.components

import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoewave.probase.core.ui.util.PremiumProductImage
import kotlin.math.abs
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.navigation.TopLevelTab

/** US dollars are always written with a dot, whatever the phone's language, and never pass through a Double. */
fun formatUsdCents(cents: Long): String {
    val absolute = abs(cents)
    return "${if (cents < 0) "-" else ""}$${absolute / 100}.${(absolute % 100).toString().padStart(2, '0')}"
}

fun iconForServiceMode(mode: ServiceMode): ImageVector = when (mode) {
    ServiceMode.DRIVE_THROUGH -> ZoeBrewIcons.Car
    ServiceMode.WALK_UP_KIOSK -> ZoeBrewIcons.Storefront
    ServiceMode.CAFE_COUNTER_PICKUP,
    ServiceMode.CAFE_DINE_IN,
    ServiceMode.CAFE_TABLE_DELIVERY -> ZoeBrewIcons.Cup
}

@Composable
fun ZoeBrewWordmark(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val strokePx = 1.6.dp.toPx()
            drawCircle(
                color = ZoeBrewPalette.DeepGreen,
                style = Stroke(width = strokePx)
            )
            val cx = size.width / 2f
            val leafPath = Path().apply {
                moveTo(cx, size.height * 0.2f)
                cubicTo(
                    size.width * 0.78f, size.height * 0.36f,
                    size.width * 0.74f, size.height * 0.72f,
                    cx, size.height * 0.8f
                )
                cubicTo(
                    size.width * 0.26f, size.height * 0.72f,
                    size.width * 0.22f, size.height * 0.36f,
                    cx, size.height * 0.2f
                )
            }
            drawPath(
                path = leafPath,
                color = ZoeBrewPalette.DeepGreen,
                style = Stroke(width = strokePx)
            )
            drawLine(
                color = ZoeBrewPalette.DeepGreen,
                start = Offset(cx, size.height * 0.34f),
                end = Offset(cx, size.height * 0.8f),
                strokeWidth = strokePx * 0.85f
            )
        }

        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 21.sp,
                        color = ZoeBrewPalette.DeepGreen
                    )
                ) {
                    append("Zoe")
                }
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp,
                        color = ZoeBrewPalette.CoastalTeal
                    )
                ) {
                    append("Brew")
                }
            }
        )
    }
}

/**
 * Renders CDN beverage photography via `:core:ui`'s [PremiumProductImage] over a
 * warm studio beverage illustration backdrop so offline mode and `@Preview` renders
 * always display curated drink visuals.
 */
@Composable
fun ZoeBrewBeverageImage(
    imageUrl: String?,
    blurHash: String?,
    artworkPaletteKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    val (bgTop, bgBottom, liquidTop, liquidBottom) = when (artworkPaletteKey) {
        "matcha_emerald" -> listOf(
            Color(0xFFEAE5DA),
            Color(0xFFD6CEBE),
            Color(0xFF2E6F3E),
            Color(0xFFEFECE0)
        )
        "boba_caramel" -> listOf(
            Color(0xFFEFE6D8),
            Color(0xFFD5BE9F),
            Color(0xFFD9A66B),
            Color(0xFF3E2211)
        )
        "kombucha_ruby" -> listOf(
            Color(0xFFF3E6DF),
            Color(0xFFDEC8BC),
            Color(0xFFB3243B),
            Color(0xFFE07A5F)
        )
        "botanical_rose" -> listOf(
            Color(0xFFF4E7E4),
            Color(0xFFE0CBC5),
            Color(0xFFC84B61),
            Color(0xFFF2BAC2)
        )
        "mocktail_citrus" -> listOf(
            Color(0xFFE7DFD5),
            Color(0xFFC8B8A6),
            Color(0xFFE78F65),
            Color(0xFFF5D8B5)
        )
        "seasonal_blossom" -> listOf(
            Color(0xFFF1E5DD),
            Color(0xFFDCC7B8),
            Color(0xFF3D7A47),
            Color(0xFFD96B78)
        )
        "smoothie_tropical" -> listOf(
            Color(0xFFF7EBD2),
            Color(0xFFE3CFA5),
            Color(0xFFF2A922),
            Color(0xFFF7CE68)
        )
        "pastry_golden" -> listOf(
            Color(0xFFF3E9DA),
            Color(0xFFDDC7AA),
            Color(0xFFC8833B),
            Color(0xFF8C531E)
        )
        else -> listOf(
            Color(0xFFEDE6DA),
            Color(0xFFD4C4AE),
            Color(0xFF9C6033),
            Color(0xFFF2EFE6)
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
    ) {
        // Studio beverage glass vector backdrop (visible immediately in Previews & before CDN finishes)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Stone table surface
            drawRect(
                color = Color(0xFFCBBBA4).copy(alpha = 0.55f),
                topLeft = Offset(0f, h * 0.74f),
                size = Size(w, h * 0.26f)
            )
            // Layered craft beverage glass
            val glassW = w * 0.42f
            val glassH = h * 0.56f
            val glassLeft = (w - glassW) / 2f
            val glassTop = h * 0.22f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(liquidTop, liquidBottom),
                    startY = glassTop,
                    endY = glassTop + glassH
                ),
                topLeft = Offset(glassLeft, glassTop),
                size = Size(glassW, glassH),
                cornerRadius = CornerRadius(glassW * 0.18f, glassW * 0.18f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = Offset(glassLeft, glassTop),
                size = Size(glassW, glassH),
                cornerRadius = CornerRadius(glassW * 0.18f, glassW * 0.18f),
                style = Stroke(width = 1.5.dp.toPx())
            )
            // Copper / bamboo straw accent
            drawLine(
                color = ZoeBrewPalette.Copper,
                start = Offset(w * 0.56f, glassTop - h * 0.1f),
                end = Offset(w * 0.48f, glassTop + glassH * 0.35f),
                strokeWidth = 2.4.dp.toPx()
            )
        }

        if (!imageUrl.isNullOrBlank()) {
            PremiumProductImage(
                imageUrl = imageUrl,
                blurHash = blurHash,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                fallbackColor = Color.Transparent
            )
        }
    }
}

@Composable
fun ZoeBrewPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingText: String? = null,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ZoeBrewPalette.PrimaryButtonGreen,
            contentColor = Color.White,
            disabledContainerColor = ZoeBrewPalette.BorderSubtle,
            disabledContentColor = ZoeBrewPalette.MutedText
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        if (trailingText != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun ZoeBrewOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.2.dp, ZoeBrewPalette.DeepGreen),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = ZoeBrewPalette.DeepGreen
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun ZoeBrewMintPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 34.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) ZoeBrewPalette.MintPill else ZoeBrewPalette.StoneChip,
        contentColor = if (enabled) ZoeBrewPalette.MintPillText else ZoeBrewPalette.MutedText
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun ZoeBrewLocationSelectorBar(
    locationTitle: String,
    /** Null when no store is chosen yet. */
    serviceMode: ServiceMode?,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ZoeBrewPalette.StoneSurface,
        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = serviceMode?.let(::iconForServiceMode) ?: ZoeBrewIcons.LocationPin,
                contentDescription = serviceMode?.displayLabel,
                tint = ZoeBrewPalette.CoastalTeal,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = listOfNotNull(locationTitle, serviceMode?.displayLabel).joinToString(" · "),
                    style = MaterialTheme.typography.titleSmall,
                    color = ZoeBrewPalette.BotanicalText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoeBrewPalette.DeepGreenElevated,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = ZoeBrewIcons.ChevronDown,
                contentDescription = "Change Location",
                tint = ZoeBrewPalette.BotanicalText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ZoeBrewCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ZoeBrewPalette.BotanicalText
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(40.dp),
        shape = CircleShape,
        color = ZoeBrewPalette.CardWhite,
        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ZoeBrewBottomNavigationBar(
    selectedTab: TopLevelTab,
    onTabSelected: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ZoeBrewPalette.NavBarCream)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = ZoeBrewPalette.BorderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopLevelTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val icon = when (tab) {
                    TopLevelTab.HOME -> ZoeBrewIcons.Home
                    TopLevelTab.MENU -> ZoeBrewIcons.Cup
                    TopLevelTab.ORDERS -> ZoeBrewIcons.Receipt
                    TopLevelTab.REWARDS -> ZoeBrewIcons.Tag
                    TopLevelTab.ACCOUNT -> ZoeBrewIcons.Person
                }
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onTabSelected(tab) }
                        .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) ZoeBrewPalette.MintPill else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) ZoeBrewPalette.DeepGreen else ZoeBrewPalette.MutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) ZoeBrewPalette.DeepGreen else ZoeBrewPalette.MutedText
                    )
                }
            }
        }
    }
}

// region Previews

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewWordmarkPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewWordmark()
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewBeverageImagePreview() {
    ZoeBrewPreviewSurface {
        listOf("coffee_amber", "matcha_emerald", "kombucha_ruby").forEach {
            ZoeBrewBeverageImage("", "", it, contentDescription = null, Modifier.size(120.dp))
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewPrimaryButtonPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewPrimaryButton("Continue", {})
        ZoeBrewPrimaryButton("Place Order", {}, trailingText = "$17.18")
        ZoeBrewPrimaryButton("Scan QR Code", {}, leadingIcon = ZoeBrewIcons.QrCode)
        ZoeBrewPrimaryButton("Disabled", {}, enabled = false)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewOutlinedButtonPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewOutlinedButton("Find a Location First", {}, leadingIcon = ZoeBrewIcons.LocationPin)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewMintPillButtonPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewMintPillButton("Reorder", {})
        ZoeBrewMintPillButton("Locked", {}, enabled = false)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewLocationSelectorBarPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewLocationSelectorBar("Marina District Kiosk", ServiceMode.DRIVE_THROUGH, "Open 24/7 · Est. ready in 4 min", {})
        ZoeBrewLocationSelectorBar("Choose a store", null, "See where you can order", {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewCircleIconButtonPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewCircleIconButton(ZoeBrewIcons.ShoppingBag, "Shopping Cart", {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewBottomNavigationBarPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewBottomNavigationBar(TopLevelTab.HOME, {})
        ZoeBrewBottomNavigationBar(TopLevelTab.ORDERS, {})
    }
}

// endregion
