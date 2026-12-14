package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class NoxGlassPalette(
    val isDark: Boolean,
    val background: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassPill: Color,
    val hairlineBorder: Color,
    val specularHighlight: Color,
    val ambientOrbPrimary: Color,
    val ambientOrbSecondary: Color,
    val accentAmber: Color,
    val accentEmerald: Color,
    val statusError: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val userBubbleBg: Color,
    val userBubbleBorder: Color,
    val codeBlockBg: Color
)

private val DarkGlassPalette = NoxGlassPalette(
    isDark = true,
    background = ObsidianBg,
    glassSurface = SmokedGlassSurface,
    glassSurfaceStrong = SmokedGlassStrong,
    glassPill = Color(0x88202430),
    hairlineBorder = DarkHairlineBorder,
    specularHighlight = DarkSpecularHighlight,
    ambientOrbPrimary = Color(0x33F5A623),
    ambientOrbSecondary = Color(0x2B10D98D),
    accentAmber = FelineAmber,
    accentEmerald = HuntingEmerald,
    statusError = CrimsonStatus,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    userBubbleBg = Color(0x38F5A623),
    userBubbleBorder = Color(0x55F5A623),
    codeBlockBg = Color(0xCC0D1017)
)

private val LightGlassPalette = NoxGlassPalette(
    isDark = false,
    background = AlabasterBg,
    glassSurface = MilkyGlassSurface,
    glassSurfaceStrong = MilkyGlassStrong,
    glassPill = Color(0xBFE8EDF5),
    hairlineBorder = LightHairlineBorder,
    specularHighlight = LightSpecularHighlight,
    ambientOrbPrimary = Color(0x2EF5A623),
    ambientOrbSecondary = Color(0x2410D98D),
    accentAmber = FelineAmberDeep,
    accentEmerald = HuntingEmeraldDeep,
    statusError = CrimsonStatus,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    userBubbleBg = Color(0x24D97706),
    userBubbleBorder = Color(0x45D97706),
    codeBlockBg = Color(0xFFE9EEF5)
)

val LocalNoxGlass = staticCompositionLocalOf { DarkGlassPalette }

private val NoxDarkColorScheme = darkColorScheme(
    primary = FelineAmber,
    onPrimary = Color(0xFF1B1200),
    primaryContainer = Color(0xFF3E2B07),
    onPrimaryContainer = FelineAmber,
    secondary = HuntingEmerald,
    onSecondary = Color(0xFF002114),
    secondaryContainer = Color(0xFF0A3324),
    onSecondaryContainer = HuntingEmerald,
    background = ObsidianBg,
    onBackground = DarkTextPrimary,
    surface = ObsidianElevated,
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF1A1D27),
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkHairlineBorder,
    error = CrimsonStatus
)

private val NoxLightColorScheme = lightColorScheme(
    primary = FelineAmberDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF78350F),
    secondary = HuntingEmeraldDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    background = AlabasterBg,
    onBackground = LightTextPrimary,
    surface = AlabasterElevated,
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFE6EBF2),
    onSurfaceVariant = LightTextSecondary,
    outline = LightHairlineBorder,
    error = CrimsonStatus
)

val NoxCatShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun NoxCatTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkGlassPalette else LightGlassPalette
    val colorScheme = if (darkTheme) NoxDarkColorScheme else NoxLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalNoxGlass provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoxCatTypography,
            shapes = NoxCatShapes,
            content = content
        )
    }
}
