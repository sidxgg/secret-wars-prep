package com.beyond.companion.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.beyond.companion.ui.settings.SettingsScreen
import com.beyond.companion.ui.statistics.StatisticsScreen
import com.beyond.companion.ui.theme.BeyondTheme
import com.beyond.companion.ui.watchpath.WatchPathScreen

@Composable
fun BeyondApp(
    repository: BeyondRepository,
    windowSizeClass: WindowSizeClass
) {
    val prefs by repository.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val showTopLevelChrome = TopLevelDestination.entries.any { it.route == currentRoute }
    val useNavigationRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
    val startDestination = if (prefs.onboardingCompleted) TopLevelDestination.HOME.route else BeyondRoutes.ONBOARDING

    BeyondTheme(
        themeMode = prefs.themeMode,
        useDynamicColor = prefs.useDynamicColor,
        reducedMotion = prefs.reducedMotionOverride
    ) {
        val navigateTopLevel: (TopLevelDestination) -> Unit = { dest ->
            navController.navigate(dest.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            bottomBar = {
                if (showTopLevelChrome && !useNavigationRail) {
                    NavigationBar {
                        TopLevelDestination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTopLevel(dest) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelChrome && useNavigationRail) {
                    NavigationRail {
                        TopLevelDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTopLevel(dest) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination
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
                                onOpenDetail = { navController.navigate(BeyondRoutes.detail(it)) },
                                onOpenExplore = { navigateTopLevel(TopLevelDestination.EXPLORE) },
                                onOpenWatchPath = { navigateTopLevel(TopLevelDestination.WATCH_PATH) },
                                onOpenSettings = { navController.navigate(BeyondRoutes.SETTINGS) }
                            )
                        }
                        composable(TopLevelDestination.EXPLORE.route) {
                            ExploreScreen(
                                repository = repository,
                                windowWidthSizeClass = windowSizeClass.widthSizeClass,
                                onOpenDetail = { navController.navigate(BeyondRoutes.detail(it)) }
                            )
                        }
                        composable(TopLevelDestination.WATCH_PATH.route) {
                            WatchPathScreen(
                                repository = repository,
                                onOpenDetail = { navController.navigate(BeyondRoutes.detail(it)) }
                            )
                        }
                        composable(TopLevelDestination.STATISTICS.route) {
                            StatisticsScreen(
                                repository = repository,
                                onOpenDetail = { navController.navigate(BeyondRoutes.detail(it)) }
                            )
                        }
                        composable(TopLevelDestination.LIBRARY.route) {
                            LibraryScreen(
                                repository = repository,
                                onOpenDetail = { navController.navigate(BeyondRoutes.detail(it)) },
                                onOpenComics = { navController.navigate(BeyondRoutes.COMICS) },
                                onOpenSettings = { navController.navigate(BeyondRoutes.SETTINGS) }
                            )
                        }
                        composable(
                            route = BeyondRoutes.DETAIL,
                            arguments = listOf(navArgument("contentId") { type = NavType.StringType })
                        ) { entry ->
                            val contentId = entry.arguments?.getString("contentId") ?: return@composable
                            DetailScreen(
                                contentId = contentId,
                                repository = repository,
                                onBack = { navController.popBackStack() },
                                onOpenRelated = { nextId -> navController.navigate(BeyondRoutes.detail(nextId)) }
                            )
                        }
                        composable(BeyondRoutes.COMICS) {
                            ComicsScreen(
                                repository = repository,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(BeyondRoutes.SETTINGS) {
                            SettingsScreen(
                                repository = repository,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
