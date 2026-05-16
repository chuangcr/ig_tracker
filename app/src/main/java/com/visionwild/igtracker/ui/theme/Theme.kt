package com.visionwild.igtracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = AccentPurple,
    onPrimary = Color.Black,
    primaryContainer = DarkAppColors.surfaceElevated,
    onPrimaryContainer = DarkAppColors.textPrimary,
    secondary = AccentBlue,
    onSecondary = Color.Black,
    secondaryContainer = DarkAppColors.surfaceCard,
    onSecondaryContainer = DarkAppColors.textPrimary,
    tertiary = AccentGreen,
    background = DarkAppColors.surface,
    onBackground = DarkAppColors.textPrimary,
    surface = DarkAppColors.surfaceCard,
    onSurface = DarkAppColors.textPrimary,
    surfaceVariant = DarkAppColors.surfaceElevated,
    onSurfaceVariant = DarkAppColors.textSecondary,
    error = AccentRed,
    onError = Color.Black,
    outline = DarkAppColors.textDisabled
)

private val LightColorScheme = lightColorScheme(
    primary = AccentPurple,
    onPrimary = Color.White,
    primaryContainer = LightAppColors.surfaceElevated,
    onPrimaryContainer = LightAppColors.textPrimary,
    secondary = AccentBlue,
    onSecondary = Color.White,
    secondaryContainer = LightAppColors.surfaceCard,
    onSecondaryContainer = LightAppColors.textPrimary,
    tertiary = AccentGreen,
    background = LightAppColors.surface,
    onBackground = LightAppColors.textPrimary,
    surface = LightAppColors.surfaceCard,
    onSurface = LightAppColors.textPrimary,
    surfaceVariant = LightAppColors.surfaceElevated,
    onSurfaceVariant = LightAppColors.textSecondary,
    error = AccentRed,
    onError = Color.White,
    outline = LightAppColors.textDisabled
)

@Composable
fun IgTrackerTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val appColors = if (darkTheme) DarkAppColors else LightAppColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
