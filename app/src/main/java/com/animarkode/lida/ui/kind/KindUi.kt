package com.animarkode.lida.ui.kind

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.progress.Progress

/** How one [Kind] presents its progress. Screens use this and never branch on the kind. */
interface KindUi {
    /** Singular name, e.g. "Movie" (chips, card meta). */
    @get:StringRes val label: Int

    /** Plural name, e.g. "Movies" (Home tabs, add sheet). */
    @get:StringRes val tabLabel: Int

    /** One-line progress for the card and "Up next"; null means nothing to show. */
    @Composable fun summary(progress: Progress): String?

    /** Large progress counter for the card and hero; null means no counter. */
    @Composable fun counter(progress: Progress): String? = null

    /** Watch/read position (e.g. a video timestamp) shown as a chip; null means none. */
    fun timestamp(progress: Progress): String? = null

    /** Text of the quick-progress button; null means the kind has no such button. */
    @Composable fun advanceLabel(progress: Progress): String?

    /** The "where I stopped" values on the details screen. */
    @Composable fun DetailsProgress(progress: Progress, modifier: Modifier = Modifier)
}

fun Kind.ui(): KindUi = when (this) {
    Kind.MOVIE -> MovieUi
    Kind.SERIES -> SeriesUi
    Kind.MANGA -> MangaUi
}
