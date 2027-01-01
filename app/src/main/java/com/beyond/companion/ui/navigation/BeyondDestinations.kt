package com.beyond.companion.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home),
    EXPLORE("explore", "Explore", Icons.Rounded.Explore),
    STATISTICS("statistics", "Stats", Icons.Rounded.Insights),
    PROFILE("profile", "Profile", Icons.Rounded.Person)
}

object BeyondRoutes {
    const val ONBOARDING = "onboarding"
    const val DETAIL = "detail/{contentId}"
    const val COMICS = "comics"

    // Organized Settings sub-pages launched from Profile tab
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_WATCH = "settings/watch"
    const val SETTINGS_MEDIA = "settings/media"
    const val SETTINGS_ACCOUNT = "settings/account"
    const val SETTINGS_DATA = "settings/data"
    const val SETTINGS_ABOUT = "settings/about"

    fun detail(contentId: String) = "detail/$contentId"
}
