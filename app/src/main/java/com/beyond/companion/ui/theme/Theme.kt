package com.beyond.companion.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import com.beyond.companion.domain.model.ThemeMode

val LocalReducedMotion = staticCompositionLocalOf { false }

private val BeyondDarkColorScheme = darkColorScheme(
    primary = CosmicViolet,
    onPrimary = WarmIvory,
    primaryContainer = CosmicVioletDark,
    onPrimaryContainer = WarmIvory,
    secondary = ElectricBlue,
    onSecondary = ObsidianBg,
    secondaryContainer = ElectricBlueMuted,
    onSecondaryContainer = WarmIvory,
    tertiary = RestrainedMagenta,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = WarmIvory,
    surface = GraphiteSurface,
    onSurface = WarmIvory,
    surfaceVariant = CharcoalSurfaceHigh,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = CharcoalSurfaceHigh,
    surfaceContainerHigh = MidnightBlueContainer,
    outline = SubtleOutline,
    outlineVariant = Color(0xFF1F2335)
)

private val BeyondLightColorScheme = lightColorScheme(
    primary = CosmicVioletLight,
    onPrimary = PureCardLight,
    primaryContainer = Color(0xFFE7E0FF),
    onPrimaryContainer = Color(0xFF1B0E54),
    secondary = ElectricBlueLight,
    onSecondary = PureCardLight,
    secondaryContainer = Color(0xFFD8F1FF),
    onSecondaryContainer = Color(0xFF04263B),
    tertiary = Color(0xFFA21CAF),
    onTertiary = PureCardLight,
    background = AlabasterBg,
    onBackground = DeepInk,
    surface = PureCardLight,
    onSurface = DeepInk,
    surfaceVariant = SoftTintLight,
    onSurfaceVariant = MutedInk,
    outline = OutlineLight
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BeyondTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    useDynamicColor: Boolean = false,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> BeyondDarkColorScheme
        else -> BeyondLightColorScheme
    }

    val motionScheme = if (reducedMotion) MotionScheme.standard() else MotionScheme.expressive()

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            typography = BeyondTypography,
            content = content
        )
    }
}
