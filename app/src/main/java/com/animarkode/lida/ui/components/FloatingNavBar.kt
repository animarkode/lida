package com.animarkode.lida.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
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
 * The design's floating pill: icon-only destinations, the current one on a tonal pill. The pill springs from
 * tab to tab with the theme's spatial motion, icons cross-fade their colour and pop slightly when chosen.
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
    val motion = LidaMotion
    // Read only in the offset lambda, so the slide moves the pill without recomposing the bar every frame.
    val indicatorOffset = animateDpAsState(
        targetValue = (ItemWidth + ItemGap) * selectedIndex.coerceAtLeast(0),
        animationSpec = motion.defaultSpatialSpec(),
        label = "navIndicatorOffset",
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
                        .offset { IntOffset(indicatorOffset.value.roundToPx(), 0) }
                        .size(ItemWidth, ItemHeight)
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
    val motion = LidaMotion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val iconColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = motion.defaultEffectsSpec(),
        label = "navIconColor",
    )
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.85f
            selected -> 1.1f
            else -> 1f
        },
        animationSpec = motion.fastSpatialSpec(),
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
