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
    background = Color(0xFF0B0C12),
    onBackground = Color(0xFFF2F3F8),
    surface = Color(0xFF0B0C12),
    onSurface = Color(0xFFF2F3F8),
    surfaceVariant = Color(0xFF1B1E2E),
    onSurfaceVariant = Color(0xFFB4B9CE),
    surfaceContainerLowest = Color(0xFF07080D),
    surfaceContainerLow = Color(0xFF11131D),
    surfaceContainer = Color(0xFF151825),
    surfaceContainerHigh = Color(0xFF1C2031),
    surfaceContainerHighest = Color(0xFF252A3F),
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
    themeMode: ThemeMode = ThemeMode.DARK,
    useDynamicColor: Boolean = false,
    reducedMotion: Boolean = false,
    comfortDensity: Boolean = true,
    highContrastBorders: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> BeyondDarkColorScheme
        else -> BeyondLightColorScheme
    }

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalComfortDensity provides comfortDensity,
        LocalHighContrastBorders provides highContrastBorders
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BeyondTypography,
            shapes = BeyondShapes,
            content = content
        )
    }
}
