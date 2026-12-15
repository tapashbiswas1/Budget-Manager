package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = AccentIndigo,
    onPrimary = Color.White,
    primaryContainer = IndigoSurfaceDark,
    onPrimaryContainer = AccentIndigoLight,
    secondary = AccentEmerald,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSurfaceDark,
    onSecondaryContainer = AccentEmeraldLight,
    tertiary = AccentSky,
    onTertiary = ObsidianBg,
    tertiaryContainer = SkySurfaceDark,
    onTertiaryContainer = AccentSky,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerHighest = Color(0xFF1A2540),
    surfaceContainerLow = ObsidianSurfaceInner,
    surfaceContainerLowest = ObsidianBg,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderSubtle,
    error = AccentRose,
    onError = Color.White,
    errorContainer = RoseSurfaceDark,
    onErrorContainer = AccentRose
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ObsidianDarkColorScheme,
        typography = Typography,
        content = content
    )
}
