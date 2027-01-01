package com.beyond.companion.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.beyond.companion.domain.model.ThemeMode

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalComfortDensity = staticCompositionLocalOf { true }
val LocalHighContrastBorders = staticCompositionLocalOf { false }
val LocalIsAmoled = staticCompositionLocalOf { true }

private val BeyondAmoledColorScheme = darkColorScheme(
    primary = Color(0xFFC4B5FD),
    onPrimary = Color(0xFF1A0D3E),
    primaryContainer = Color(0xFF2E1C66),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF67E8F9),
    onSecondary = Color(0xFF042F3D),
    secondaryContainer = Color(0xFF0E3442),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFFF472B6),
    onTertiary = Color(0xFF4A072B),
    tertiaryContainer = Color(0xFF4F1336),
    onTertiaryContainer = Color(0xFFFCE7F3),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F6FA),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF5F6FA),
    surfaceVariant = Color(0xFF11121A),
    onSurfaceVariant = Color(0xFFA7ADC4),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0B0C12),
    surfaceContainer = Color(0xFF10121B),
    surfaceContainerHigh = Color(0xFF171A26),
    surfaceContainerHighest = Color(0xFF202436),
    outline = Color(0xFF33384F),
    outlineVariant = Color(0xFF1E2232),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

private val BeyondDarkColorScheme = darkColorScheme(
    primary = Color(0xFFC4B5FD),
    onPrimary = Color(0xFF1F1247),
    primaryContainer = Color(0xFF372473),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF143852),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFFF9A8D4),
    onTertiary = Color(0xFF4A0E2E),
    tertiaryContainer = Color(0xFF5B1B3E),
    onTertiaryContainer = Color(0xFFFCE7F3),
    background = Color(0xFF0A0B11),
    onBackground = Color(0xFFF2F3F8),
    surface = Color(0xFF0A0B11),
    onSurface = Color(0xFFF2F3F8),
    surfaceVariant = Color(0xFF1A1D2C),
    onSurfaceVariant = Color(0xFFB4B9CE),
    surfaceContainerLowest = Color(0xFF06070B),
    surfaceContainerLow = Color(0xFF11131E),
    surfaceContainer = Color(0xFF161927),
    surfaceContainerHigh = Color(0xFF1E2234),
    surfaceContainerHighest = Color(0xFF272C42),
    outline = Color(0xFF3D435C),
    outlineVariant = Color(0xFF262B3E),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

private val BeyondLightColorScheme = lightColorScheme(
    primary = Color(0xFF5B21B6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Color(0xFF0369A1),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFBE185D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFCE7F3),
    onTertiaryContainer = Color(0xFF500724),
    background = Color(0xFFF7F7FB),
    onBackground = Color(0xFF141622),
    surface = Color(0xFFF7F7FB),
    onSurface = Color(0xFF141622),
    surfaceVariant = Color(0xFFE9EBF5),
    onSurfaceVariant = Color(0xFF4A4F66),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF0F1F8),
    surfaceContainerHigh = Color(0xFFE6E8F2),
    outline = Color(0xFF7B819A),
    outlineVariant = Color(0xFFD2D5E4)
)

val BeyondShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BeyondTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    amoledBlack: Boolean = true,
    useDynamicColor: Boolean = false,
    reducedMotion: Boolean = false,
    comfortDensity: Boolean = true,
    highContrastBorders: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val usePitchBlack = darkTheme && (themeMode == ThemeMode.AMOLED || amoledBlack)

    val context = LocalContext.current
    val baseScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        usePitchBlack -> BeyondAmoledColorScheme
        darkTheme -> BeyondDarkColorScheme
        else -> BeyondLightColorScheme
    }

    // Preserve system dynamic accents while forcing true pitch-black AMOLED canvas when enabled
    val finalScheme = if (usePitchBlack && useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        baseScheme.copy(
            background = Color(0xFF000000),
            surface = Color(0xFF000000),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF0A0B10),
            surfaceContainer = Color(0xFF10121A),
            surfaceContainerHigh = Color(0xFF171A26)
        )
    } else {
        baseScheme
    }

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalComfortDensity provides comfortDensity,
        LocalHighContrastBorders provides highContrastBorders,
        LocalIsAmoled provides usePitchBlack
    ) {
        MaterialTheme(
            colorScheme = finalScheme,
            typography = BeyondTypography,
            shapes = BeyondShapes,
            content = content
        )
    }
}
