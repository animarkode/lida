package com.animarkode.lida.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.ui.kind.Segment
import com.animarkode.lida.ui.theme.SegmentShape
import com.animarkode.lida.ui.theme.numberSmall

/** The progress line of a list row: small chips such as "S 3", "E 7" and a clock with "24:10". */
@Composable
fun ProgressSegments(
    segments: List<Segment>,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        segments.forEach { segment ->
            Row(
                modifier = Modifier
                    .height(26.dp)
                    .background(containerColor, SegmentShape)
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (segment.isTime) {
                    Icon(
                        painterResource(R.drawable.ic_schedule),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                }
                if (segment.prefix.isNotEmpty()) {
                    Text(segment.prefix, style = MaterialTheme.typography.numberSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(segment.value, style = MaterialTheme.typography.numberSmall.copy(fontWeight = FontWeight.SemiBold))
            }
        }
    }
}
