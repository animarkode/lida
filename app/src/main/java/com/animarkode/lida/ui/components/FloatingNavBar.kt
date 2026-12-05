package com.animarkode.lida.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.ui.theme.LidaMotion

/** Test tag of the pill that marks the current destination. */
const val NAV_INDICATOR_TAG = "nav_indicator"

/** One destination of the floating bar. */
class NavDestination(val route: String, @param:StringRes val label: Int, @param:DrawableRes val icon: Int)

private val ItemWidth = 64.dp
private val ItemHeight = 48.dp
private val ItemGap = 4.dp

/**
 * The design's floating pill: icon-only destinations, the current one on a tonal pill. The pill stretches from
 * tab to tab on springs and the chosen icon pops slightly; nothing fades.
 * Each destination is a selectable tab named by its label.
 */
@Composable
fun FloatingNavBar(
    destinations: List<NavDestination>,
    current: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navLabel = stringResource(R.string.nav_main)
    val selectedIndex = destinations.indexOfFirst { it.route == current }
    // The pill is two edges on springs. The edge in front is stiff and the one behind is soft, so the pill
    // stretches towards the new tab and then pulls its tail in: a pure shape-and-position move, no fading.
    var lastIndex by remember { mutableIntStateOf(selectedIndex) }
    val movingRight = selectedIndex >= lastIndex
    SideEffect { lastIndex = selectedIndex }
    val step = ItemWidth + ItemGap
    val target = step * selectedIndex.coerceAtLeast(0)
    // Read only in the layout block below, so the move re-lays out the pill without recomposing the bar.
    val leftEdge = animateDpAsState(
        targetValue = target,
        animationSpec = if (movingRight) LidaMotion.trailingEdgeSpec() else LidaMotion.leadingEdgeSpec(),
        label = "navPillLeft",
    )
    val rightEdge = animateDpAsState(
        targetValue = target + ItemWidth,
        animationSpec = if (movingRight) LidaMotion.leadingEdgeSpec() else LidaMotion.trailingEdgeSpec(),
        label = "navPillRight",
    )
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
        modifier = modifier.semantics { contentDescription = navLabel },
    ) {
        Box(modifier = Modifier.padding(4.dp)) {
            if (selectedIndex >= 0) {
                val pillColor = MaterialTheme.colorScheme.surfaceContainerHighest
                Box(
                    modifier = Modifier
                        .layout { measurable, _ ->
                            val left = leftEdge.value.roundToPx()
                            val width = (rightEdge.value - leftEdge.value).roundToPx().coerceAtLeast(0)
                            val placeable = measurable.measure(Constraints.fixed(width, ItemHeight.roundToPx()))
                            layout(width, placeable.height) { placeable.placeRelative(left, 0) }
                        }
                        .testTag(NAV_INDICATOR_TAG)
                        .clip(CircleShape)
                        .drawBehind { drawRect(pillColor) },
                )
            }
            Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(ItemGap)) {
                destinations.forEachIndexed { index, destination ->
                    NavItem(
                        destination = destination,
                        selected = index == selectedIndex,
                        onClick = { if (index != selectedIndex) onNavigate(destination.route) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NavItem(destination: NavDestination, selected: Boolean, onClick: () -> Unit) {
    val label = stringResource(destination.label)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val iconColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.85f
            selected -> 1.1f
            else -> 1f
        },
        animationSpec = LidaMotion.fastSpatialSpec(),
        label = "navIconScale",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(ItemWidth, ItemHeight)
            .clip(CircleShape)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
    ) {
        Icon(
            painterResource(destination.icon),
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        )
    }
}
