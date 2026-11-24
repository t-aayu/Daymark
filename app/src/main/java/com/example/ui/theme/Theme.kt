package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.AppAccent
import com.example.model.ThemeMode

private val DaymarkShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Immutable
data class DaymarkBrandColors(
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val cyanHighlight: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val isDark: Boolean
) {
    val heroBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(gradientStart, gradientMid, gradientEnd)
        )
}

val LocalDaymarkBrandColors = staticCompositionLocalOf {
    DaymarkBrandColors(
        gradientStart = DaymarkDeepBlue,
        gradientMid = DaymarkPrimaryBlue,
        gradientEnd = DaymarkCyan,
        cyanHighlight = DaymarkLightCyan,
        glassSurface = Color.White.copy(alpha = 0.78f),
        glassSurfaceStrong = Color.White.copy(alpha = 0.92f),
        glassBorder = DaymarkLightOutline.copy(alpha = 0.75f),
        glassHighlight = Color.White.copy(alpha = 0.65f),
        isDark = false
    )
}

private fun buildDarkScheme(accent: AppAccent): ColorScheme {
    val (primary, onPrimary, container, onContainer, secondary) = when (accent) {
        AppAccent.DAYMARK_BLUE -> AccentTuple(
            DaymarkBlueDark, DaymarkBlueOnDark, DaymarkBlueContainerDark, DaymarkBlueOnContainerDark, DaymarkCyan
        )
        AppAccent.DEEP_TEAL -> AccentTuple(
            DeepTealDark, DeepTealOnDark, DeepTealContainerDark, DeepTealOnContainerDark, DaymarkLightCyan
        )
        AppAccent.SLATE_BLUE -> AccentTuple(
            SlateBlueDark, SlateBlueOnDark, SlateBlueContainerDark, SlateBlueOnContainerDark, Color(0xFF63C5DA)
        )
        AppAccent.FOREST_SAGE -> AccentTuple(
            ForestSageDark, ForestSageOnDark, ForestSageContainerDark, ForestSageOnContainerDark, Color(0xFF56C9B8)
        )
        AppAccent.WARM_TERRACOTTA -> AccentTuple(
            WarmTerracottaDark, WarmTerracottaOnDark, WarmTerracottaContainerDark, WarmTerracottaOnContainerDark, Color(0xFFF0B475)
        )
    }

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = secondary,
        onSecondary = DaymarkDarkBackground,
        secondaryContainer = DaymarkDarkSurfaceHigh,
        onSecondaryContainer = DaymarkDarkPrimaryText,
        tertiary = DaymarkLightCyan,
        onTertiary = DaymarkDarkBackground,
        background = DaymarkDarkBackground,
        onBackground = DaymarkDarkPrimaryText,
        surface = DaymarkDarkSurface,
        onSurface = DaymarkDarkPrimaryText,
        surfaceVariant = DaymarkDarkSurfaceContainer,
        onSurfaceVariant = DaymarkDarkSecondaryText,
        surfaceContainerLow = DaymarkDarkSurface,
        surfaceContainer = DaymarkDarkSurfaceContainer,
        surfaceContainerHigh = DaymarkDarkSurfaceHigh,
        outline = DaymarkDarkOutline,
        outlineVariant = DaymarkDarkOutlineVariant,
        error = CoralErrorDark,
        onError = DaymarkDarkBackground
    )
}

private fun buildLightScheme(accent: AppAccent): ColorScheme {
    val (primary, onPrimary, container, onContainer, secondary) = when (accent) {
        AppAccent.DAYMARK_BLUE -> AccentTuple(
            DaymarkBlueLight, DaymarkBlueOnLight, DaymarkBlueContainerLight, DaymarkBlueOnContainerLight, DaymarkCyan
        )
        AppAccent.DEEP_TEAL -> AccentTuple(
            DeepTealLight, DeepTealOnLight, DeepTealContainerLight, DeepTealOnContainerLight, DaymarkCyan
        )
        AppAccent.SLATE_BLUE -> AccentTuple(
            SlateBlueLight, SlateBlueOnLight, SlateBlueContainerLight, SlateBlueOnContainerLight, Color(0xFF0097A7)
        )
        AppAccent.FOREST_SAGE -> AccentTuple(
            ForestSageLight, ForestSageOnLight, ForestSageContainerLight, ForestSageOnContainerLight, Color(0xFF1F9D8B)
        )
        AppAccent.WARM_TERRACOTTA -> AccentTuple(
            WarmTerracottaLight, WarmTerracottaOnLight, WarmTerracottaContainerLight, WarmTerracottaOnContainerLight, Color(0xFFD17A47)
        )
    }

    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = DaymarkLightSurfaceHigh,
        onSecondaryContainer = DaymarkLightPrimaryText,
        tertiary = DaymarkCyan,
        onTertiary = Color.White,
        background = DaymarkLightBackground,
        onBackground = DaymarkLightPrimaryText,
        surface = DaymarkLightSurface,
        onSurface = DaymarkLightPrimaryText,
        surfaceVariant = DaymarkLightSecondaryBackground,
        onSurfaceVariant = DaymarkLightSecondaryText,
        surfaceContainerLow = DaymarkLightSurface,
        surfaceContainer = DaymarkLightSecondaryBackground,
        surfaceContainerHigh = DaymarkLightSurfaceHigh,
        outline = DaymarkLightOutline,
        outlineVariant = DaymarkLightOutlineVariant,
        error = CoralError,
        onError = Color.White
    )
}

private fun buildBrandColors(
    darkTheme: Boolean,
    accent: AppAccent,
    useDynamicColor: Boolean,
    colorScheme: ColorScheme
): DaymarkBrandColors {
    val (gStart, gMid, gEnd, cyanHl) = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) {
            AccentQuad(
                colorScheme.primaryContainer,
                colorScheme.primary.copy(alpha = 0.88f),
                colorScheme.tertiary,
                colorScheme.tertiaryContainer
            )
        } else {
            AccentQuad(
                colorScheme.primary,
                colorScheme.primary.copy(alpha = 0.9f),
                colorScheme.tertiary,
                colorScheme.primaryContainer
            )
        }
    } else {
        when (accent) {
            AppAccent.DAYMARK_BLUE -> AccentQuad(
                DaymarkDeepBlue, DaymarkPrimaryBlue, DaymarkCyan, DaymarkLightCyan
            )
            AppAccent.DEEP_TEAL -> AccentQuad(
                Color(0xFF0A5754), Color(0xFF0F766E), Color(0xFF00B8C9), Color(0xFF8EF0E6)
            )
            AppAccent.SLATE_BLUE -> AccentQuad(
                Color(0xFF243B64), Color(0xFF3E5C8A), Color(0xFF2A97B8), Color(0xFFA9DCF5)
            )
            AppAccent.FOREST_SAGE -> AccentQuad(
                Color(0xFF1A4B37), Color(0xFF2E6E53), Color(0xFF2FA38F), Color(0xFFA4ECD5)
            )
            AppAccent.WARM_TERRACOTTA -> AccentQuad(
                Color(0xFF8C361E), Color(0xFFB85234), Color(0xFFE08C4B), Color(0xFFFFD4B8)
            )
        }
    }

    return if (darkTheme) {
        DaymarkBrandColors(
            gradientStart = gStart,
            gradientMid = gMid,
            gradientEnd = gEnd,
            cyanHighlight = cyanHl,
            glassSurface = colorScheme.surface.copy(alpha = 0.76f),
            glassSurfaceStrong = colorScheme.surfaceContainer.copy(alpha = 0.90f),
            glassBorder = Color.White.copy(alpha = 0.11f),
            glassHighlight = Color.White.copy(alpha = 0.07f),
            isDark = true
        )
    } else {
        DaymarkBrandColors(
            gradientStart = gStart,
            gradientMid = gMid,
            gradientEnd = gEnd,
            cyanHighlight = cyanHl,
            glassSurface = colorScheme.surface.copy(alpha = 0.82f),
            glassSurfaceStrong = colorScheme.surface.copy(alpha = 0.94f),
            glassBorder = colorScheme.outline.copy(alpha = 0.55f),
            glassHighlight = Color.White.copy(alpha = 0.72f),
            isDark = false
        )
    }
}

private data class AccentTuple(
    val primary: Color,
    val onPrimary: Color,
    val container: Color,
    val onContainer: Color,
    val secondary: Color
)

private data class AccentQuad(
    val start: Color,
    val mid: Color,
    val end: Color,
    val highlight: Color
)

fun isDynamicColorSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun isDaymarkDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun DaymarkTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appAccent: AppAccent = AppAccent.DAYMARK_BLUE,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = isDaymarkDarkTheme(themeMode)
    val context = LocalContext.current

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkScheme(appAccent)
        else -> buildLightScheme(appAccent)
    }

    val brandColors = buildBrandColors(
        darkTheme = darkTheme,
        accent = appAccent,
        useDynamicColor = useDynamicColor,
        colorScheme = colorScheme
    )

    CompositionLocalProvider(LocalDaymarkBrandColors provides brandColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = DaymarkShapes,
            content = content
        )
    }
}
