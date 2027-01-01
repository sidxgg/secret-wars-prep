package com.beyond.companion.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home),
    EXPLORE("explore", "Explore", Icons.Rounded.Explore),
    WATCH_PATH("watch_path", "Watch Path", Icons.Rounded.Timeline),
    STATISTICS("statistics", "Statistics", Icons.Rounded.AutoGraph),
    LIBRARY("library", "My Library", Icons.Rounded.CollectionsBookmark)
}

object BeyondRoutes {
    const val ONBOARDING = "onboarding"
    const val DETAIL = "detail/{contentId}"
    const val COMICS = "comics"
    const val SETTINGS = "settings"

    fun detail(contentId: String) = "detail/$contentId"
}
