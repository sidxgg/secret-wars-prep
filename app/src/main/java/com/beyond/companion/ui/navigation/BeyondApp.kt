package com.beyond.companion.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.ui.comics.ComicsScreen
import com.beyond.companion.ui.detail.DetailScreen
import com.beyond.companion.ui.explore.ExploreScreen
import com.beyond.companion.ui.home.HomeScreen
import com.beyond.companion.ui.library.LibraryScreen
import com.beyond.companion.ui.onboarding.OnboardingScreen
import com.beyond.companion.ui.settings.SettingsCategory
import com.beyond.companion.ui.settings.SettingsSubScreen
import com.beyond.companion.ui.statistics.StatisticsScreen
import com.beyond.companion.ui.theme.BeyondTheme

@Composable
fun BeyondApp(
    repository: BeyondRepository,
    windowSizeClass: WindowSizeClass
) {
    val prefs by repository.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())

    BeyondTheme(
        themeMode = prefs.themeMode,
        amoledBlack = prefs.amoledBlack,
        useDynamicColor = prefs.useDynamicColor,
        reducedMotion = prefs.reducedMotionOverride,
        comfortDensity = prefs.comfortDensity,
        highContrastBorders = prefs.highContrastBorders
    ) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination
        val topLevelRoutes = remember { TopLevelDestination.entries.map { it.route }.toSet() }
        val showChrome = currentDestination?.route in topLevelRoutes
        val useRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

        val startDest = if (prefs.onboardingCompleted) TopLevelDestination.HOME.route else BeyondRoutes.ONBOARDING

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        val contentHost: @Composable (Modifier) -> Unit = { mod ->
            NavHost(
                navController = navController,
                startDestination = startDest,
                modifier = mod,
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) }
            ) {
                composable(BeyondRoutes.ONBOARDING) {
                    OnboardingScreen(
                        repository = repository,
                        onFinished = {
                            navController.navigate(TopLevelDestination.HOME.route) {
                                popUpTo(BeyondRoutes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }
                composable(TopLevelDestination.HOME.route) {
                    HomeScreen(
                        repository = repository,
                        onOpenDetail = { id -> navController.navigate(BeyondRoutes.detail(id)) },
                        onOpenExplore = { navigateTopLevel(TopLevelDestination.EXPLORE.route) },
                        onOpenStats = { navigateTopLevel(TopLevelDestination.STATISTICS.route) }
                    )
                }
                composable(TopLevelDestination.EXPLORE.route) {
                    ExploreScreen(
                        repository = repository,
                        onOpenDetail = { id -> navController.navigate(BeyondRoutes.detail(id)) }
                    )
                }
                composable(TopLevelDestination.STATISTICS.route) {
                    StatisticsScreen(
                        repository = repository,
                        onOpenDetail = { id -> navController.navigate(BeyondRoutes.detail(id)) }
                    )
                }
                composable(TopLevelDestination.PROFILE.route) {
                    LibraryScreen(
                        repository = repository,
                        onOpenDetail = { id -> navController.navigate(BeyondRoutes.detail(id)) },
                        onOpenComics = { navController.navigate(BeyondRoutes.COMICS) },
                        onOpenSettingsRoute = { route -> navController.navigate(route) }
                    )
                }
                composable(
                    route = BeyondRoutes.DETAIL,
                    arguments = listOf(navArgument("contentId") { type = NavType.StringType }),
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(280)) + fadeIn(tween(220))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(240)) + fadeOut(tween(180))
                    }
                ) { entry ->
                    val contentId = entry.arguments?.getString("contentId") ?: return@composable
                    DetailScreen(
                        contentId = contentId,
                        repository = repository,
                        onBack = { navController.popBackStack() },
                        onOpenDetail = { id -> navController.navigate(BeyondRoutes.detail(id)) }
                    )
                }
                composable(BeyondRoutes.COMICS) {
                    ComicsScreen(
                        repository = repository,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(BeyondRoutes.SETTINGS_APPEARANCE) {
                    SettingsSubScreen(SettingsCategory.APPEARANCE, repository) { navController.popBackStack() }
                }
                composable(BeyondRoutes.SETTINGS_WATCH) {
                    SettingsSubScreen(SettingsCategory.WATCH, repository) { navController.popBackStack() }
                }
                composable(BeyondRoutes.SETTINGS_MEDIA) {
                    SettingsSubScreen(SettingsCategory.MEDIA, repository) { navController.popBackStack() }
                }
                composable(BeyondRoutes.SETTINGS_ACCOUNT) {
                    SettingsSubScreen(SettingsCategory.ACCOUNT, repository) { navController.popBackStack() }
                }
                composable(BeyondRoutes.SETTINGS_DATA) {
                    SettingsSubScreen(SettingsCategory.DATA, repository) { navController.popBackStack() }
                }
                composable(BeyondRoutes.SETTINGS_ABOUT) {
                    SettingsSubScreen(SettingsCategory.ABOUT, repository) { navController.popBackStack() }
                }
            }
        }

        if (useRail && showChrome) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    TopLevelDestination.entries.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) }
                        )
                    }
                }
                contentHost(Modifier.weight(1f))
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { _ ->
                Box(modifier = Modifier.fillMaxSize()) {
                    contentHost(Modifier.fillMaxSize())

                    if (showChrome) {
                        FloatingBottomPillNav(
                            currentRoute = currentDestination?.route,
                            onSelect = ::navigateTopLevel,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomPillNav(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        tonalElevation = 10.dp,
        shadowElevation = 18.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopLevelDestination.entries.forEach { dest ->
                val selected = currentRoute == dest.route
                val pillColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "pillBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "pillFg"
                )

                Surface(
                    shape = CircleShape,
                    color = pillColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(dest.route) }
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (selected) 16.dp else 14.dp,
                            vertical = 10.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = dest.label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp)
                        )
                        if (selected) {
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
