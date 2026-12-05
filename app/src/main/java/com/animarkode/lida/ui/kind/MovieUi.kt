package com.animarkode.lida.ui.kind

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.animarkode.lida.R
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.Progress

internal object MovieUi : KindUi {
    override val label = R.string.kind_movie
    override val tabLabel = R.string.tab_movies
    override val icon = R.drawable.ic_movie
    override val addLabel = R.string.add_movie
    override val newTitle = R.string.sheet_new_movie
    override val titleHint = R.string.title_hint_movie
    override val activeStatus = R.string.status_watching
    override val continueHeading = R.string.home_continue_watching
    override val alsoHeading = R.string.home_also_watching

    @Composable
    override fun segments(progress: Progress): List<Segment> {
        val time = timestamp(progress) ?: return listOf(Segment(prefix = "", value = stringResource(R.string.not_started)))
        return listOf(Segment(prefix = "", value = time, isTime = true))
    }

    override fun tiles(progress: Progress): List<Tile> = listOf(Tile(R.string.field_stopped_at, timestamp(progress) ?: "–"))

    @Composable
    override fun position(progress: Progress): String = timestamp(progress) ?: stringResource(R.string.not_started)

    private fun timestamp(progress: Progress): String? = (progress as? MovieProgress)?.timestamp
}
