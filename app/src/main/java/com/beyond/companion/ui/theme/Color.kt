package com.beyond.companion.ui.theme

import androidx.compose.ui.graphics.Color
import com.beyond.companion.domain.model.RelevanceTier

// Dark-first cosmic multiverse foundational palette
val ObsidianBg = Color(0xFF090A10)
val GraphiteSurface = Color(0xFF11131D)
val CharcoalSurfaceHigh = Color(0xFF191D2C)
val MidnightBlueContainer = Color(0xFF1E2842)
val CosmicViolet = Color(0xFF7C5CFF)
val CosmicVioletDark = Color(0xFF33236E)
val ElectricBlue = Color(0xFF38BDF8)
val ElectricBlueMuted = Color(0xFF153247)
val RestrainedMagenta = Color(0xFFD946EF)
val WarmIvory = Color(0xFFF4F2EC)
val MutedSlate = Color(0xFFA3AABF)
val SubtleOutline = Color(0xFF2B3045)

// Light theme counterpart
val AlabasterBg = Color(0xFFF7F6F2)
val PureCardLight = Color(0xFFFFFFFF)
val SoftTintLight = Color(0xFFECEEF6)
val DeepInk = Color(0xFF141622)
val MutedInk = Color(0xFF4F566B)
val CosmicVioletLight = Color(0xFF5634D9)
val ElectricBlueLight = Color(0xFF0369A1)
val OutlineLight = Color(0xFFD5D9E6)

// Restrained Tier accents (always paired with text/icon for accessibility)
fun tierAccentColor(tier: RelevanceTier): Color = when (tier) {
    RelevanceTier.TIER_1_ESSENTIAL -> Color(0xFF38BDF8)
    RelevanceTier.TIER_2_STRONGLY_RECOMMENDED -> Color(0xFFA78BFA)
    RelevanceTier.TIER_3_OPTIONAL_CONTEXT -> Color(0xFF94A3B8)
    RelevanceTier.TIER_4_BONUS_COMPLETIONIST -> Color(0xFF64748B)
}

fun parseHexColor(hex: String, fallback: Color = ObsidianBg): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
