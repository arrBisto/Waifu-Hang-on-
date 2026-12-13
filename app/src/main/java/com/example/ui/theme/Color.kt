package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val ObsidianVoid = Color(0xFF07050A)
val CarbonPanel = Color(0xFF141019)
val CarbonSurface = Color(0xFF1D1724)
val CarbonBorder = Color(0xFF3A2029)

val NeonCrimson = Color(0xFFFF2438)
val DemonGlow = Color(0xFFFF4D5E)
val CrimsonDeep = Color(0xFF8C0D1D)

val EmberGold = Color(0xFFFFB020)
val OverdriveWhite = Color(0xFFFFF2F2)
val PlasmaCyan = Color(0xFF00E5FF)
val SakuraPink = Color(0xFFFF68B4)
val MysticEmerald = Color(0xFF2BFF9E)
val InfernoOrange = Color(0xFFFF6A1A)

val HudTextPrimary = Color(0xFFF9F4F6)
val HudTextSecondary = Color(0xFFB5A9B3)
val HudTextDim = Color(0xFF7B6F7A)

val UnderglowPalette = listOf(
    0xFFFF2438L to "CRIMSON",
    0xFF00E5FFL to "CYBER CYAN",
    0xFFFF68B4L to "SAKURA",
    0xFF2BFF9EL to "MYSTIC JADE",
    0xFFFFB020L to "HELLFIRE GOLD",
    0xFFB366FFL to "VIOLET PULSE"
)

fun parseHexColor(hex: String, fallback: Color = NeonCrimson): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}
