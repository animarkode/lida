package com.animarkode.lida.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.animarkode.lida.R
import com.animarkode.lida.feature.details.DetailsScreen
import com.animarkode.lida.feature.edit.EditScreen
import com.animarkode.lida.feature.home.HomeScreen
import com.animarkode.lida.feature.list.ListScreen

private const val HOME = "home"
private const val LIBRARY = "list"
private const val DETAILS = "details/{id}"
/** Test tag of the bottom navigation bar. */
const val BOTTOM_BAR_TAG = "bottom_nav"
private const val EDIT = "edit?id={id}"

/** Route to the details screen of the item with [id]. */
fun detailsRoute(id: String) = "details/$id"

private class TopLevelTab(val route: String, @param:StringRes val label: Int, @param:DrawableRes val icon: Int)

private val TopLevelTabs = listOf(
    TopLevelTab(HOME, R.string.nav_home, R.drawable.ic_home),
    TopLevelTab(LIBRARY, R.string.nav_library, R.drawable.ic_library),
)

/**
 * Runs [action] only while this destination is the resumed one, so repeated taps
 * during a transition can't pop the start destination or push duplicate screens.
 */
private inline fun NavBackStackEntry.ifResumed(action: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) action()
}

/**
 * Pops the back stack on behalf of [entry], but only when [entry] is still the top destination and at
 * least STARTED. A second tap on a back button therefore cannot pop the screen underneath: once the
 * first pop has run, [entry] is no longer the current entry (and has dropped below STARTED), so the
 * call is ignored.
 *
 * STARTED rather than RESUMED because a deleted item makes Details pop itself as soon as it is composed
 * again under the Edit screen's exit transition, when it is only STARTED.
 */
private fun NavController.popIfCurrent(entry: NavBackStackEntry) {
    if (currentBackStackEntry?.id == entry.id && entry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
        popBackStack()
    }
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val showBottomBar = TopLevelTabs.any { it.route == currentRoute }

    // The outer Scaffold owns only the bottom bar. Its own content insets are zeroed so the inner screen
    // Scaffolds keep handling the status bar, and the bottom padding (bar height, system inset included)
    // is applied and consumed below, so the inner Scaffolds never add the navigation-bar inset again.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(modifier = Modifier.testTag(BOTTOM_BAR_TAG)) {
                    TopLevelTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { if (currentRoute != tab.route) navController.navigateToTab(tab.route) },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { outerPadding ->
        val bottom = PaddingValues(bottom = outerPadding.calculateBottomPadding())
        NavHost(
            navController = navController,
            startDestination = HOME,
            modifier = Modifier.padding(bottom).consumeWindowInsets(bottom),
        ) {
            composable(HOME) { entry ->
                HomeScreen(
                    onAdd = { entry.ifResumed { navController.navigate("edit") } },
                    onOpen = { id -> entry.ifResumed { navController.navigate(detailsRoute(id)) } },
                )
            }
            composable(LIBRARY) { entry ->
                ListScreen(
                    onAdd = { entry.ifResumed { navController.navigate("edit") } },
                    onOpen = { id -> entry.ifResumed { navController.navigate(detailsRoute(id)) } },
                )
            }
            composable(
                route = DETAILS,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                DetailsScreen(
                    onBack = { navController.popIfCurrent(entry) },
                    onEdit = { id -> entry.ifResumed { navController.navigate("edit?id=$id") } },
                )
            }
            composable(
                route = EDIT,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { entry ->
                EditScreen(onDone = { entry.ifResumed { navController.popBackStack() } })
            }
        }
    }
}

/** Standard bottom-navigation behaviour: one instance per tab, each tab's state saved and restored. */
private fun NavController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
