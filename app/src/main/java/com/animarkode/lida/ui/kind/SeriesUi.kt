package com.animarkode.lida.ui.kind

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.data.model.progress.Progress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.ui.components.StopValue

internal object SeriesUi : KindUi {
    override val label = R.string.kind_series
    override val tabLabel = R.string.tab_series
    override val positionIcon = R.drawable.ic_schedule

    @Composable
    override fun summary(progress: Progress): String? {
        val series = series(progress)
        val episode = series.episode ?: return series.timestamp
        return stringResource(R.string.season_episode, series.season ?: 1, episode)
    }

    @Composable
    override fun counter(progress: Progress): String {
        val series = series(progress)
        val episode = series.episode ?: return stringResource(R.string.season_episode_empty)
        return stringResource(R.string.season_episode, series.season ?: 1, episode)
    }

    @Composable
    override fun position(progress: Progress): String? = series(progress).timestamp

    @Composable
    override fun advanceLabel(progress: Progress): String {
        val episode = series(progress).episode
        return if (episode != null) {
            stringResource(R.string.watched_episode, episode)
        } else {
            stringResource(R.string.start_episode)
        }
    }

    @Composable
    override fun DetailsProgress(progress: Progress, modifier: Modifier) {
        val series = series(progress)
        val none = stringResource(R.string.value_none)
        Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StopValue(stringResource(R.string.field_season), series.season?.toString() ?: none, Modifier.weight(1f), accent = true)
            StopValue(stringResource(R.string.field_episode), series.episode?.toString() ?: none, Modifier.weight(1f), accent = true)
            StopValue(stringResource(R.string.field_timestamp), series.timestamp ?: none, Modifier.weight(1f))
        }
    }

    private fun series(progress: Progress) = progress as? SeriesProgress ?: SeriesProgress()
}
