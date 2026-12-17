package com.zoewave.probase.seacatz.mobile.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Shared Coastal Accent & Semantic Tokens (seacatz_design_system.md)
val SeaGlass = Color(0xFFD9F0EC)
val OnSeaGlass = Color(0xFF0B3D38)
val Sand = Color(0xFFF5F1EA)
val OnSand = Color(0xFF2A2620)
val Navy = Color(0xFF0F1F2E)

val Favorable = Color(0xFF0F6B4E)
val OnFavorable = Color(0xFFFFFFFF)
val FavorableContainer = Color(0xFFD3F4E6)
val OnFavorableContainer = Color(0xFF063B2A)

val Mixed = Color(0xFF9A4800)
val OnMixed = Color(0xFFFFFFFF)
val MixedContainer = Color(0xFFFFEAD5)
val OnMixedContainer = Color(0xFF522500)

// Dark mode semantic containers for night/pre-dawn readability
val DarkSeaGlass = Color(0xFF143A36)
val DarkOnSeaGlass = Color(0xFFC5ECE6)
val DarkSand = Color(0xFF26231E)
val DarkOnSand = Color(0xFFEDE7DC)
val DarkFavorable = Color(0xFF6CD9B4)
val DarkFavorableContainer = Color(0xFF094230)
val DarkOnFavorableContainer = Color(0xFFD3F4E6)
val DarkMixed = Color(0xFFFFB77C)
val DarkMixedContainer = Color(0xFF522500)
val DarkOnMixedContainer = Color(0xFFFFEAD5)

// Light Palette (Default for outdoor sunlight legibility)
val LightPrimary = Color(0xFF00374E)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFF0B4F6C)
val LightOnPrimaryContainer = Color(0xFFE3F3FF)
val LightSecondary = Color(0xFF006875)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFD1F7FF)
val LightOnSecondaryContainer = Color(0xFF00363D)
val LightTertiary = Color(0xFF901A0F)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFDAD4)
val LightOnTertiaryContainer = Color(0xFF680100)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)
val LightBackground = Color(0xFFF8F9FC)
val LightOnBackground = Color(0xFF191C1E)
val LightSurface = Color(0xFFF8F9FC)
val LightSurfaceDim = Color(0xFFD9DADD)
val LightSurfaceBright = Color(0xFFF8F9FC)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF3F3F6)
val LightSurfaceContainer = Color(0xFFEDEEF0)
val LightSurfaceContainerHigh = Color(0xFFE7E8EB)
val LightSurfaceContainerHighest = Color(0xFFE1E2E5)
val LightOnSurface = Color(0xFF191C1E)
val LightSurfaceVariant = Color(0xFFDCE3EA)
val LightOnSurfaceVariant = Color(0xFF41484D)
val LightOutline = Color(0xFF71787E)
val LightOutlineVariant = Color(0xFFC0C7CE)
val LightInverseSurface = Color(0xFF2E3133)
val LightInverseOnSurface = Color(0xFFF0F1F3)
val LightInversePrimary = Color(0xFF97CDEF)

// Dark Palette (Pre-dawn & night checks)
val DarkPrimary = Color(0xFF97CDEF)
val DarkOnPrimary = Color(0xFF00344A)
val DarkPrimaryContainer = Color(0xFF0B4F6C)
val DarkOnPrimaryContainer = Color(0xFFC5E7FF)
val DarkSecondary = Color(0xFF7DD3E3)
val DarkOnSecondary = Color(0xFF00363D)
val DarkSecondaryContainer = Color(0xFF004F58)
val DarkOnSecondaryContainer = Color(0xFFD1F7FF)
val DarkTertiary = Color(0xFFFFB4A8)
val DarkOnTertiary = Color(0xFF680100)
val DarkTertiaryContainer = Color(0xFF901A0F)
val DarkOnTertiaryContainer = Color(0xFFFFDAD4)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)
val DarkBackground = Color(0xFF111416)
val DarkOnBackground = Color(0xFFE1E2E5)
val DarkSurface = Color(0xFF111416)
val DarkSurfaceDim = Color(0xFF111416)
val DarkSurfaceBright = Color(0xFF37393C)
val DarkSurfaceContainerLowest = Color(0xFF0C0F10)
val DarkSurfaceContainerLow = Color(0xFF191C1E)
val DarkSurfaceContainer = Color(0xFF1D2022)
val DarkSurfaceContainerHigh = Color(0xFF282A2C)
val DarkSurfaceContainerHighest = Color(0xFF323537)
val DarkOnSurface = Color(0xFFE1E2E5)
val DarkSurfaceVariant = Color(0xFF41484D)
val DarkOnSurfaceVariant = Color(0xFFC0C7CE)
val DarkOutline = Color(0xFF8A9298)
val DarkOutlineVariant = Color(0xFF41484D)
val DarkInverseSurface = Color(0xFFE1E2E5)
val DarkInverseOnSurface = Color(0xFF2E3133)
val DarkInversePrimary = Color(0xFF2A6482)

@Immutable
data class SeaCatzExtendedColors(
    val seaGlass: Color,
    val onSeaGlass: Color,
    val sand: Color,
    val onSand: Color,
    val favorable: Color,
    val favorableContainer: Color,
    val onFavorableContainer: Color,
    val mixed: Color,
    val mixedContainer: Color,
    val onMixedContainer: Color,
)

val LightSeaCatzExtendedColors = SeaCatzExtendedColors(
    seaGlass = SeaGlass,
    onSeaGlass = OnSeaGlass,
    sand = Sand,
    onSand = OnSand,
    favorable = Favorable,
    favorableContainer = FavorableContainer,
    onFavorableContainer = OnFavorableContainer,
    mixed = Mixed,
    mixedContainer = MixedContainer,
    onMixedContainer = OnMixedContainer,
)

val DarkSeaCatzExtendedColors = SeaCatzExtendedColors(
    seaGlass = DarkSeaGlass,
    onSeaGlass = DarkOnSeaGlass,
    sand = DarkSand,
    onSand = DarkOnSand,
    favorable = DarkFavorable,
    favorableContainer = DarkFavorableContainer,
    onFavorableContainer = DarkOnFavorableContainer,
    mixed = DarkMixed,
    mixedContainer = DarkMixedContainer,
    onMixedContainer = DarkOnMixedContainer,
)

val LocalSeaCatzColors = staticCompositionLocalOf { LightSeaCatzExtendedColors }
