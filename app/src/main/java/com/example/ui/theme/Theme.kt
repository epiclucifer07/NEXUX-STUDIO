package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalIsDarkStudioTheme = staticCompositionLocalOf { false }

private val NexusCreamLightColorScheme = lightColorScheme(
    primary = RoastBrown,
    onPrimary = Color(0xFFFFFBF5),
    primaryContainer = Color(0xFFEAD6C3),
    onPrimaryContainer = EspressoTextPrimary,
    secondary = CaramelAccent,
    onSecondary = Color(0xFFFFFBF5),
    secondaryContainer = Color(0xFFF3E2CE),
    onSecondaryContainer = EspressoTextPrimary,
    tertiary = WarmAmber,
    onTertiary = Color(0xFFFFFBF5),
    background = CreamBackground,
    onBackground = EspressoTextPrimary,
    surface = CreamSurface,
    onSurface = EspressoTextPrimary,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = ChestnutTextSecondary,
    surfaceContainerHigh = CreamSurfaceHigh,
    outline = CreamOutline,
    outlineVariant = Color(0xFFE6D8C5),
    error = TerracottaRose,
    onError = Color(0xFFFFFBF5)
)

private val NexusEspressoDarkColorScheme = darkColorScheme(
    primary = LatteGold,
    onPrimary = EspressoTextPrimary,
    primaryContainer = Color(0xFF4A3328),
    onPrimaryContainer = LatteTextPrimary,
    secondary = CaramelAccent,
    onSecondary = EspressoTextPrimary,
    secondaryContainer = Color(0xFF3E2B21),
    onSecondaryContainer = LatteTextPrimary,
    tertiary = WarmAmber,
    onTertiary = EspressoTextPrimary,
    background = EspressoBackground,
    onBackground = LatteTextPrimary,
    surface = EspressoSurface,
    onSurface = LatteTextPrimary,
    surfaceVariant = EspressoSurfaceVariant,
    onSurfaceVariant = OatTextSecondary,
    surfaceContainerHigh = EspressoSurfaceHigh,
    outline = EspressoOutline,
    outlineVariant = Color(0xFF3A2A22),
    error = TerracottaRose,
    onError = Color.White
)

val NexusShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

enum class AppThemeMode {
    LIGHT, DARK, SYSTEM
}

@Composable
fun NexusStudioTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) NexusEspressoDarkColorScheme else NexusCreamLightColorScheme

    CompositionLocalProvider(LocalIsDarkStudioTheme provides useDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NexusTypography,
            shapes = NexusShapes,
            content = content
        )
    }
}
