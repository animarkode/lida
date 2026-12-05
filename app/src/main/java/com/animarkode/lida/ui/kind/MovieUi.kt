package com.animarkode.lida.ui.kind

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.Progress
import com.animarkode.lida.ui.components.StopValue

internal object MovieUi : KindUi {
    override val label = R.string.kind_movie
    override val tabLabel = R.string.tab_movies
    override val positionIcon = R.drawable.ic_schedule

    @Composable
    override fun summary(progress: Progress): String? = timestamp(progress)

    @Composable
    override fun position(progress: Progress): String? = timestamp(progress)

    @Composable
    override fun advanceLabel(progress: Progress): String? = null

    @Composable
    override fun DetailsProgress(progress: Progress, modifier: Modifier) {
        Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StopValue(
                stringResource(R.string.field_timestamp),
                timestamp(progress) ?: stringResource(R.string.value_none),
                Modifier.weight(1f),
            )
        }
    }

    private fun timestamp(progress: Progress): String? = (progress as? MovieProgress)?.timestamp
}
