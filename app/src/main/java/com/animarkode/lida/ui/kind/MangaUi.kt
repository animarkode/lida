package com.animarkode.lida.ui.kind

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.Progress
import com.animarkode.lida.ui.components.StopValue

internal object MangaUi : KindUi {
    override val label = R.string.kind_manga
    override val tabLabel = R.string.tab_manga

    /** "Vol. 2 · Ch. 15 · p. 12", leaving out unset parts; null when nothing is set. */
    @Composable
    override fun summary(progress: Progress): String? {
        val manga = manga(progress)
        return listOfNotNull(
            manga.volume?.let { stringResource(R.string.volume_short, it) },
            manga.chapter?.let { stringResource(R.string.chapter_short, it) },
            manga.page?.let { stringResource(R.string.page_short, it) },
        ).joinToString(SEPARATOR).ifEmpty { null }
    }

    @Composable
    override fun counter(progress: Progress): String =
        summary(progress) ?: stringResource(R.string.manga_progress_empty)

    @Composable
    override fun advanceLabel(progress: Progress): String {
        val chapter = manga(progress).chapter
        return if (chapter != null) {
            stringResource(R.string.read_chapter, chapter)
        } else {
            stringResource(R.string.start_chapter)
        }
    }

    @Composable
    override fun DetailsProgress(progress: Progress, modifier: Modifier) {
        val manga = manga(progress)
        val none = stringResource(R.string.value_none)
        Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StopValue(stringResource(R.string.field_volume), manga.volume?.toString() ?: none, Modifier.weight(1f), accent = true)
            StopValue(stringResource(R.string.field_chapter), manga.chapter?.toString() ?: none, Modifier.weight(1f), accent = true)
            StopValue(stringResource(R.string.field_page), manga.page?.toString() ?: none, Modifier.weight(1f))
        }
    }

    private fun manga(progress: Progress) = progress as? MangaProgress ?: MangaProgress()

    private const val SEPARATOR = " · "
}
