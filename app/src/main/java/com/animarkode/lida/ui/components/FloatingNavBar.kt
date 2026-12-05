package com.animarkode.lida.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R

/** One destination of the floating bar. */
class NavDestination(val route: String, @param:StringRes val label: Int, @param:DrawableRes val icon: Int)

/**
 * The design's floating pill: icon-only destinations, the current one on a tonal pill. Each destination is a
 * selectable tab named by its label.
 */
@Composable
fun FloatingNavBar(
    destinations: List<NavDestination>,
    current: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navLabel = stringResource(R.string.nav_main)
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
        modifier = modifier.semantics { contentDescription = navLabel },
    ) {
        Row(modifier = Modifier.padding(4.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            destinations.forEach { destination ->
                val selected = destination.route == current
                val label = stringResource(destination.label)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 64.dp, height = 48.dp)
                        .clip(CircleShape)
                        .selectable(selected = selected, role = Role.Tab, onClick = { if (!selected) onNavigate(destination.route) })
                        .semantics { contentDescription = label },
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                        contentColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(width = 64.dp, height = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(painterResource(destination.icon), contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}
