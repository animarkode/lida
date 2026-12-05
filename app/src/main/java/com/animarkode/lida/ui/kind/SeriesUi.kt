package com.animarkode.lida.ui.kind

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.animarkode.lida.R
import com.animarkode.lida.data.model.progress.Progress
import com.animarkode.lida.data.model.progress.SeriesProgress

internal object SeriesUi : KindUi {
    override val label = R.string.kind_series
    override val tabLabel = R.string.tab_series
    override val icon = R.drawable.ic_series
    override val addLabel = R.string.add_series
    override val newTitle = R.string.sheet_new_series
    override val titleHint = R.string.title_hint_series
    override val activeStatus = R.string.status_watching
    override val continueHeading = R.string.home_continue_watching
    override val alsoHeading = R.string.home_also_watching

    @Composable
    override fun segments(progress: Progress): List<Segment> {
        val series = series(progress)
        return listOfNotNull(
            Segment(stringResource(R.string.segment_season), series.season.orDash()),
            Segment(stringResource(R.string.segment_episode), series.episode.orDash()),
            series.timestamp?.let { Segment(prefix = "", value = it, isTime = true) },
        )
    }

    override fun tiles(progress: Progress): List<Tile> {
        val series = series(progress)
        return listOf(
            Tile(R.string.field_season, series.season.orDash()),
            Tile(R.string.field_episode, series.episode.orDash()),
            Tile(R.string.field_stopped_at, series.timestamp ?: "–"),
        )
    }

    @Composable
    override fun position(progress: Progress): String {
        val series = series(progress)
        val episode = stringResource(R.string.segment_season) + series.season.orDash() + " " +
            stringResource(R.string.segment_episode) + series.episode.orDash()
        return series.timestamp?.let { "$episode, $it" } ?: episode
    }

    private fun series(progress: Progress) = progress as? SeriesProgress ?: SeriesProgress()
}
