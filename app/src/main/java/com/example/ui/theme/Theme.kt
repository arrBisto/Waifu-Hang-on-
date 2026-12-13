package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DemonRiderColorScheme = darkColorScheme(
    primary = NeonCrimson,
    onPrimary = OverdriveWhite,
    primaryContainer = CrimsonDeep,
    onPrimaryContainer = OverdriveWhite,
    secondary = EmberGold,
    onSecondary = ObsidianVoid,
    secondaryContainer = CarbonSurface,
    onSecondaryContainer = EmberGold,
    tertiary = PlasmaCyan,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = HudTextPrimary,
    surface = CarbonPanel,
    onSurface = HudTextPrimary,
    surfaceVariant = CarbonSurface,
    onSurfaceVariant = HudTextSecondary,
    outline = CarbonBorder,
    error = NeonCrimson,
    onError = OverdriveWhite
)

@Composable
fun WaifuHangOnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DemonRiderColorScheme,
        typography = Typography,
        content = content
    )
}
