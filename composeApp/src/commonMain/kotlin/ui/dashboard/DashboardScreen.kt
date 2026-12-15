package ui.dashboard

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass
import nav.dashboard.DashboardBottomNavHost
import nav.dashboard.DashboardBottomNavItem

@Composable
fun DashboardScreen(
    navHostController: NavHostController,
    bottomNavHostController: NavHostController = rememberNavController(),
) {
    val navBackStackEntry by bottomNavHostController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val layoutType = dashboardNavLayoutType(currentWindowAdaptiveInfoV2())

    NavigationSuiteScaffold(
        layoutType = layoutType,
        navigationSuiteItems = {
            DashboardBottomNavItem.entries.forEach { navItem ->
                val selected = currentRoute == navItem.route::class.qualifiedName
                item(
                    icon = { Icon(navItem.icon, contentDescription = navItem.title) },
                    selected = selected,
                    onClick = {
                        if (!selected) {
                            bottomNavHostController.navigate(navItem.route) {
                                popUpTo(bottomNavHostController.graph.findStartDestination().id)
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) {
        // The navigation component handles the insets on its own side; the content
        // only needs the remaining sides so it never draws under system bars.
        val contentInsetSides = when (layoutType) {
            NavigationSuiteType.NavigationRail -> WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End
            else -> WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        }
        val innerPadding = WindowInsets.safeDrawing.only(contentInsetSides).asPaddingValues()
        DashboardBottomNavHost(navHostController, bottomNavHostController, innerPadding)
    }
}

/**
 * Unlike [androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo],
 * a compact height (landscape phone) still gets a rail so vertical space isn't wasted on a bottom bar.
 * Tabletop keeps the bar so navigation stays on the bottom (interactive) half.
 */
private fun dashboardNavLayoutType(adaptiveInfo: WindowAdaptiveInfo): NavigationSuiteType = when {
    adaptiveInfo.windowPosture.isTabletop -> NavigationSuiteType.NavigationBar
    adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> NavigationSuiteType.NavigationRail
    else -> NavigationSuiteType.NavigationBar
}
