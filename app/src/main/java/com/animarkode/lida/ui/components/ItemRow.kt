package com.animarkode.lida.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.ui.kind.ui

/** A tappable row: kind icon, title, and the progress chips under it. */
@Composable
fun ItemRow(
    item: WatchItem,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kindUi = item.kind.ui()
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Icon(painterResource(kindUi.icon), contentDescription = stringResource(kindUi.label))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                ProgressSegments(kindUi.segments(item.progress))
            }
        }
    }
}

/** Shape of row [index] of [count] in a grouped list: round outer corners, small inner ones. */
fun groupedShape(index: Int, count: Int): Shape {
    val round = 24.dp
    val small = 4.dp
    return RoundedCornerShape(
        topStart = if (index == 0) round else small,
        topEnd = if (index == 0) round else small,
        bottomStart = if (index == count - 1) round else small,
        bottomEnd = if (index == count - 1) round else small,
    )
}
