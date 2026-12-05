package com.animarkode.lida.ui.kind

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animarkode.lida.R
import com.animarkode.lida.data.model.progress.Progress

/** Placeholder until manga progress gets its own UI. */
internal object MangaUi : KindUi {
    override val label = R.string.kind_manga
    override val tabLabel = R.string.tab_manga

    @Composable
    override fun summary(progress: Progress): String? = null

    @Composable
    override fun advanceLabel(progress: Progress): String? = null

    @Composable
    override fun DetailsProgress(progress: Progress, modifier: Modifier) = Unit
}
