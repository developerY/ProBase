package com.zoewave.probase.zoebrew.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ZoeBrewPalette {
    val CreamBackground = Color(0xFFFAF8F2)
    val NavBarCream = Color(0xFFF6F3EB)
    val StoneSurface = Color(0xFFF3F1E9)
    val StoneChip = Color(0xFFEBE8DE)
    val CardWhite = Color(0xFFFFFFFF)
    val DeepGreen = Color(0xFF073624)
    val DeepGreenElevated = Color(0xFF154D37)
    val PrimaryButtonGreen = Color(0xFF062E1F)
    val BotanicalText = Color(0xFF0B291D)
    val MintPill = Color(0xFFCFF6DF)
    val MintCardTint = Color(0xFFD7F8E5)
    val MintPillText = Color(0xFF0A3824)
    val SageSubtext = Color(0xFFA8DEC0)
    val CoastalTeal = Color(0xFF1D617A)
    val SkyBlue = Color(0xFFCBE7FF)
    val SkyBlueText = Color(0xFF0B3B59)
    val Copper = Color(0xFF9E582F)
    val PeachBadge = Color(0xFFFCE2D4)
    val WarmGold = Color(0xFFFCE2A6)
    val WarmGoldBar = Color(0xFFF2C879)
    val WarmGoldText = Color(0xFF3E2C04)
    val RoseOfferBg = Color(0xFFFDF0F2)
    val RoseOfferText = Color(0xFF5D1925)
    val TerracottaAlert = Color(0xFFB3362A)
    val BorderSubtle = Color(0xFFDCDAD0)
    val MutedText = Color(0xFF565F59)
}

private val ZoeBrewLightColors = lightColorScheme(
    primary = ZoeBrewPalette.DeepGreen,
    onPrimary = Color.White,
    primaryContainer = ZoeBrewPalette.MintPill,
    onPrimaryContainer = ZoeBrewPalette.MintPillText,
    secondary = ZoeBrewPalette.CoastalTeal,
    onSecondary = Color.White,
    secondaryContainer = ZoeBrewPalette.SkyBlue,
    onSecondaryContainer = ZoeBrewPalette.SkyBlueText,
    tertiary = ZoeBrewPalette.Copper,
    onTertiary = Color.White,
    tertiaryContainer = ZoeBrewPalette.WarmGold,
    onTertiaryContainer = ZoeBrewPalette.WarmGoldText,
    background = ZoeBrewPalette.CreamBackground,
    onBackground = ZoeBrewPalette.BotanicalText,
    surface = ZoeBrewPalette.CardWhite,
    onSurface = ZoeBrewPalette.BotanicalText,
    surfaceVariant = ZoeBrewPalette.StoneSurface,
    onSurfaceVariant = ZoeBrewPalette.MutedText,
    outline = ZoeBrewPalette.BorderSubtle,
    outlineVariant = ZoeBrewPalette.StoneChip,
    error = ZoeBrewPalette.TerracottaAlert
)

val ZoeBrewTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 31.sp,
        lineHeight = 37.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 31.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun ZoeBrewTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ZoeBrewLightColors,
        typography = ZoeBrewTypography,
        content = content
    )
}
