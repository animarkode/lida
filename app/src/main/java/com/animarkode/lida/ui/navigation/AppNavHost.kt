package com.animarkode.lida.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation.NavBackStackEntry
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.animarkode.lida.R
import com.animarkode.lida.ui.theme.LidaMotion
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.feature.edit.EditResult
import com.animarkode.lida.feature.edit.EditSheet
import com.animarkode.lida.feature.home.HomeScreen
import com.animarkode.lida.feature.list.ListScreen
import com.animarkode.lida.feature.stats.StatsScreen
import com.animarkode.lida.ui.components.FloatingNavBar
import com.animarkode.lida.ui.components.NavDestination
import com.animarkode.lida.ui.kind.ui
import kotlinx.coroutines.launch
import java.util.UUID

private const val HOME = "home"
private const val LIBRARY = "list"
private const val STATS = "stats"

/** Test tag of the floating navigation bar. */
internal const val BOTTOM_BAR_TAG = "bottom_nav"

/** Test tag of the add button beside the bar. */
internal const val ADD_BUTTON_TAG = "add_button"

private val Destinations = listOf(
    NavDestination(HOME, R.string.nav_home, R.drawable.ic_home),
    NavDestination(LIBRARY, R.string.nav_library, R.drawable.ic_library),
    NavDestination(STATS, R.string.nav_stats, R.drawable.ic_stats),
)


/** +1 when moving to a tab on the right of the bar, -1 to the left, 0 otherwise. */
private fun tabDirection(from: NavBackStackEntry, to: NavBackStackEntry): Int {
    val order = Destinations.map { it.route }
    val a = order.indexOf(from.destination.route)
    val b = order.indexOf(to.destination.route)
    return if (a < 0 || b < 0) 0 else (b - a).coerceIn(-1, 1)
}

/** Room the floating bar takes at the bottom: its 56dp, its 24dp margin and some air above it. */
private val FloatingBarClearance = 120.dp

/** An open add/edit sheet. [key] is new for every opening, see [EditSheet]. */
private data class SheetRequest(val id: String?, val kind: Kind?, val key: String = UUID.randomUUID().toString())

private val SheetRequestSaver = listSaver<SheetRequest?, String?>(
    save = { request -> if (request == null) emptyList() else listOf(request.id, request.kind?.name, request.key) },
    restore = { values -> SheetRequest(values[0], values[1]?.let(Kind::valueOf), checkNotNull(values[2])) },
)

@Composable
fun AppNavHost(undoViewModel: UndoViewModel = viewModel(factory = UndoViewModel.Factory)) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    var homeKind by rememberSaveable { mutableStateOf(Kind.MOVIE) }
    var sheet by rememberSaveable(stateSaver = SheetRequestSaver) { mutableStateOf(null) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentBottom = systemBottom + FloatingBarClearance

    fun onResult(result: EditResult?) {
        sheet = null
        if (result == null) return
        val message = when (result) {
            is EditResult.Added -> resources.getString(R.string.snack_added, result.title)
            is EditResult.Updated -> resources.getString(R.string.snack_updated, result.title)
            is EditResult.Deleted -> resources.getString(R.string.snack_deleted, result.title)
        }
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val action = snackbar.showSnackbar(message, actionLabel = resources.getString(R.string.undo), duration = SnackbarDuration.Long)
            if (action == SnackbarResult.ActionPerformed) undoViewModel.undo(result.receipt)
        }
    }

    val motion = LidaMotion
    // Tabs move only spatially, never fade: the new screen slides in over the old one, which drifts a quarter
    // width the other way underneath (parallax). Both ride the same spring, so the pair moves as one surface.
    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        val direction = tabDirection(initialState, targetState)
        slideInHorizontally(motion.screenSpatialSpec()) { width -> direction * width }
    }
    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        val direction = tabDirection(initialState, targetState)
        slideOutHorizontally(motion.screenSpatialSpec()) { width -> -direction * width / 4 }
    }

    // A Surface rather than a bare background, so everything drawn here gets onSurface as its content colour.
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = HOME,
                enterTransition = enter,
                exitTransition = exit,
                popEnterTransition = enter,
                popExitTransition = exit,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(HOME) {
                    HomeScreen(
                        onOpen = { id -> sheet = SheetRequest(id = id, kind = null) },
                        onKindShown = { homeKind = it },
                        bottomPadding = contentBottom,
                    )
                }
                composable(LIBRARY) {
                    ListScreen(onOpen = { id -> sheet = SheetRequest(id = id, kind = null) }, bottomPadding = contentBottom)
                }
                composable(STATS) { StatsScreen(bottomPadding = contentBottom) }
            }

            // The content fades out under the bar so it never collides with the floating controls.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(systemBottom + 132.dp)
                    .background(Brush.verticalGradient(0f to Color.Transparent, 0.7f to MaterialTheme.colorScheme.surface)),
            )

            AnimatedVisibility(
                visible = menuOpen,
                enter = fadeIn(motion.defaultEffectsSpec()),
                exit = fadeOut(motion.fastEffectsSpec()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { menuOpen = false },
                )
            }

            AnimatedVisibility(
                visible = menuOpen,
                // The items bring their own staggered motion; the container only keeps them composed until they leave.
                enter = EnterTransition.None,
                exit = ExitTransition.None,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 57.dp, bottom = systemBottom + 92.dp),
            ) {
                AddMenu(onPick = { kind ->
                    menuOpen = false
                    sheet = SheetRequest(id = null, kind = kind)
                })
            }

            Row(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = systemBottom + 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FloatingNavBar(
                    destinations = Destinations,
                    current = currentRoute,
                    onNavigate = { route ->
                        menuOpen = false
                        navController.navigateToTab(route)
                    },
                    modifier = Modifier.testTag(BOTTOM_BAR_TAG),
                )
                AddButton(
                    onHome = currentRoute == HOME,
                    homeKind = homeKind,
                    menuOpen = menuOpen,
                    onAdd = { kind -> sheet = SheetRequest(id = null, kind = kind) },
                    onToggleMenu = { menuOpen = !menuOpen },
                )
            }

            SnackbarHost(
                snackbar,
                modifier = Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = systemBottom + 92.dp),
            )
        }
    }

    sheet?.let { request -> EditSheet(id = request.id, kind = request.kind, key = request.key, onDone = ::onResult) }
}

/** On Home the button adds the kind shown there; elsewhere it opens the kind menu. */
@Composable
private fun AddButton(onHome: Boolean, homeKind: Kind, menuOpen: Boolean, onAdd: (Kind) -> Unit, onToggleMenu: () -> Unit) {
    val motion = LidaMotion
    val radius by animateDpAsState(if (menuOpen) 28.dp else 16.dp, motion.fastSpatialSpec(), label = "fabRadius")
    // The plus turns into a cross (a plus at 45°); the extra half turn gives the spring something to play with.
    val rotation by animateFloatAsState(if (menuOpen) 135f else 0f, motion.defaultSpatialSpec(), label = "fabRotation")
    val description = when {
        onHome -> stringResource(homeKind.ui().addLabel)
        menuOpen -> stringResource(R.string.add_menu_close)
        else -> stringResource(R.string.add)
    }
    FloatingActionButton(
        onClick = { if (onHome) onAdd(homeKind) else onToggleMenu() },
        shape = RoundedCornerShape(radius),
        // The design's light action button: primary is the light grey of the dark theme.
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag(ADD_BUTTON_TAG),
    ) {
        Icon(
            painterResource(R.drawable.ic_add),
            contentDescription = description,
            modifier = Modifier.graphicsLayer { rotationZ = rotation },
        )
    }
}

/** The kind menu above the add button. Items rise from the button one after another, nearest first. */
@Composable
private fun AnimatedVisibilityScope.AddMenu(onPick: (Kind) -> Unit) {
    val kinds = listOf(Kind.SERIES, Kind.MOVIE, Kind.MANGA)
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        kinds.forEachIndexed { index, kind ->
            // Items grow out of the add button; the farther ones on softer springs, so they arrive one after
            // another without timed delays. Scale and position only, no fading.
            val fromButton = kinds.lastIndex - index
            val stiffness = 900f / (1 + fromButton)
            val itemMotion = Modifier.animateEnterExit(
                enter = scaleIn(spring(dampingRatio = 0.7f, stiffness = stiffness), initialScale = 0f, transformOrigin = TransformOrigin(1f, 1f)) +
                    slideInVertically(spring(dampingRatio = 0.75f, stiffness = stiffness)) { height -> height * (fromButton + 1) },
                exit = scaleOut(LidaMotion.fastSpatialSpec(), targetScale = 0f, transformOrigin = TransformOrigin(1f, 1f)) +
                    slideOutVertically(LidaMotion.fastSpatialSpec()) { height -> height * (fromButton + 1) },
            )
            val label = stringResource(kind.ui().label)
            // The extended FAB keeps its text out of the semantics tree, so the item is named explicitly.
            ExtendedFloatingActionButton(
                onClick = { onPick(kind) },
                icon = { Icon(painterResource(kind.ui().icon), contentDescription = null, modifier = Modifier.size(24.dp)) },
                text = { Text(label) },
                modifier = itemMotion.semantics { contentDescription = label },
            )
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
