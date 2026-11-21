package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DaymarkDarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = OnAmberGold,
    primaryContainer = AmberGoldContainer,
    onPrimaryContainer = AmberGoldLight,
    secondary = WarmSand,
    onSecondary = OnAmberGold,
    secondaryContainer = WarmSandContainer,
    onSecondaryContainer = WarmSand,
    tertiary = SageSuccess,
    onTertiary = OnAmberGold,
    background = ObsidianBackground,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = HairlineOutline,
    outlineVariant = HairlineOutlineVariant,
    error = CoralError,
    onError = ObsidianBackground
)

private val DaymarkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DaymarkTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DaymarkDarkColorScheme,
        typography = AppTypography,
        shapes = DaymarkShapes,
        content = content
    )
}
