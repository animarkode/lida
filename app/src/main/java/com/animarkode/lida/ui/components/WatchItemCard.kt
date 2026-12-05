package com.animarkode.lida.ui.components

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.ui.theme.numberMedium
import com.animarkode.lida.ui.theme.numberSmall

@Composable
fun WatchItemCard(
    item: WatchItem,
    onClick: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Transitional (Task 4 replaces this with per-kind progress UI).
    val series = item.progress as? SeriesProgress
    val season = series?.season
    val episode = series?.episode
    val timestamp = series?.timestamp ?: (item.progress as? MovieProgress)?.timestamp
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    metaText(item),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (item.kind == Kind.SERIES) {
                    key(item.id) {
                        AnimatedCounterText(
                            if (episode != null) {
                                stringResource(R.string.season_episode, season ?: 1, episode)
                            } else {
                                stringResource(R.string.season_episode_empty)
                            },
                            style = MaterialTheme.typography.numberMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                timestamp?.let { TimecodeChip(it) }
                if (item.status == Status.FINISHED && item.rating != null && item.rating in 1..5) {
                    RatingStars(item.rating)
                }
                Spacer(Modifier.weight(1f))
                if (item.kind == Kind.SERIES && item.status == Status.WATCHING) {
                    FilledTonalButton(
                        onClick = onIncrement,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 12.dp, end = 16.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            if (episode != null) {
                                stringResource(R.string.watched_episode, episode)
                            } else {
                                stringResource(R.string.start_episode)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimecodeChip(timestamp: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = androidx.compose.ui.graphics.Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 28.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_schedule),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                timestamp,
                style = MaterialTheme.typography.numberSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Series · Platform · 2 days ago"; a missing platform is omitted. */
@Composable
internal fun metaText(item: WatchItem): String {
    val kind = stringResource(if (item.kind == Kind.SERIES) R.string.kind_series else R.string.kind_movie)
    val justNow = stringResource(R.string.just_now)
    val whenText = remember(item.updatedAt, justNow) {
        val now = System.currentTimeMillis()
        if (now - item.updatedAt < DateUtils.MINUTE_IN_MILLIS) {
            justNow
        } else {
            DateUtils.getRelativeTimeSpanString(item.updatedAt, now, DateUtils.MINUTE_IN_MILLIS).toString()
        }
    }
    return listOfNotNull(kind, item.platform?.takeIf { it.isNotBlank() }, whenText).joinToString(" · ")
}
