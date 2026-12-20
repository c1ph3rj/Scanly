package `in`.c1ph3rj.scanly.navigation

import androidx.navigation.NavHostController

private val tabRoutes = setOf(
    ScanlyDestination.Home.route,
    ScanlyDestination.Library.route,
    ScanlyDestination.Tools.route,
    ScanlyDestination.Settings.route,
)

/**
 * Shows a tab for a widget or launcher shortcut. From another tab this is a normal tab switch.
 * Over any other screen the tab opens on top: a switch would close a page editor, signature or PDF
 * tool with unsaved work without asking, and this way Back returns to it.
 */
internal fun NavHostController.openTabFromOutside(route: String) {
    val current = currentDestination?.route
    when {
        // Already open over another screen. Home holds all the tabs, so it still has to select one.
        current == route && route != ScanlyDestination.Home.route -> Unit
        current == null || current in tabRoutes -> navigateScanlyTopLevel(this, route)
        else -> navigate(route) { launchSingleTop = true }
    }
}
