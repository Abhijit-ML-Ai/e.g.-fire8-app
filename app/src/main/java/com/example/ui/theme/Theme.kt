package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArenaDarkColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = OnAccentDark,
    primaryContainer = ColorTokens.AmberContainer,
    onPrimaryContainer = SolarGold,
    secondary = TacticalCyan,
    onSecondary = OnAccentDark,
    secondaryContainer = ColorTokens.CyanContainer,
    onSecondaryContainer = TacticalCyan,
    tertiary = CrimsonFire,
    onTertiary = TextPrimary,
    tertiaryContainer = ColorTokens.CrimsonContainer,
    onTertiaryContainer = CrimsonFire,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = ElevatedSlate,
    outline = BorderSteel,
    outlineVariant = ColorTokens.SubtleDivider,
    error = CrimsonFire,
    onError = TextPrimary
)

private object ColorTokens {
    val AmberContainer = androidx.compose.ui.graphics.Color(0xFF332100)
    val CyanContainer = androidx.compose.ui.graphics.Color(0xFF002A33)
    val CrimsonContainer = androidx.compose.ui.graphics.Color(0xFF380C17)
    val SubtleDivider = androidx.compose.ui.graphics.Color(0xFF202838)
}

val ArenaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LigaArenaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArenaDarkColorScheme,
        typography = AppTypography,
        shapes = ArenaShapes,
        content = content
    )
}
