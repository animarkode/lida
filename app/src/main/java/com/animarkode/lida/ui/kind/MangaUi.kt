package com.animarkode.lida.ui.kind

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.animarkode.lida.R
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.Progress

internal object MangaUi : KindUi {
    override val label = R.string.kind_manga
    override val tabLabel = R.string.tab_manga
    override val icon = R.drawable.ic_manga
    override val addLabel = R.string.add_manga
    override val newTitle = R.string.sheet_new_manga
    override val titleHint = R.string.title_hint_manga
    override val activeStatus = R.string.status_reading
    override val continueHeading = R.string.home_continue_reading
    override val alsoHeading = R.string.home_also_reading
    override val hasPlatform = false

    /** Volume and chapter always; the page only once set. */
    @Composable
    override fun segments(progress: Progress): List<Segment> {
        val manga = manga(progress)
        return listOfNotNull(
            Segment(stringResource(R.string.segment_volume), manga.volume.orDash()),
            Segment(stringResource(R.string.segment_chapter), manga.chapter.orDash()),
            manga.page?.let { Segment(stringResource(R.string.segment_page), it.toString()) },
        )
    }

    override fun tiles(progress: Progress): List<Tile> {
        val manga = manga(progress)
        return listOf(
            Tile(R.string.field_volume, manga.volume.orDash()),
            Tile(R.string.field_chapter, manga.chapter.orDash()),
            Tile(R.string.field_page, manga.page.orDash()),
        )
    }

    @Composable
    override fun position(progress: Progress): String = segments(progress).joinToString(" ") { it.prefix + it.value }

    private fun manga(progress: Progress) = progress as? MangaProgress ?: MangaProgress()
}
