package com.zoewave.probase.gotmind.mobile.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.zoewave.probase.gotmind.model.AppTheme
import com.zoewave.probase.gotmind.model.ColorPalette

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF003915),
    primaryContainer = Color(0xFF15803D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFF86EFAC),
    tertiary = Color(0xFFA7F3D0)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF16A34A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF052E16),
    secondary = Color(0xFF22C55E),
    tertiary = Color(0xFF15803D)
)

@Composable
fun GotMindTheme(
    appTheme: AppTheme = AppTheme.SYSTEM,
    palette: ColorPalette = ColorPalette.DEFAULT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (appTheme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when (palette) {
        ColorPalette.DEFAULT -> if (darkTheme) DarkColorScheme else LightColorScheme
        ColorPalette.CORAL -> if (darkTheme) CoralDarkColors else CoralLightColors
        ColorPalette.FOREST -> if (darkTheme) ForestDarkColors else ForestLightColors
        ColorPalette.OCEAN -> if (darkTheme) OceanDarkColors else OceanLightColors
        ColorPalette.MATERIAL_EXPRESSIVE -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
