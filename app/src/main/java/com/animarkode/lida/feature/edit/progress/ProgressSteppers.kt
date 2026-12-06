package com.animarkode.lida.feature.edit.progress

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.ui.theme.numberTile

/** The stepper rows of a draft; movies have none (only the timecode). */
@Composable
internal fun ProgressSteppers(draft: ProgressDraft, onDraftChange: (ProgressDraft) -> Unit) {
    when (draft) {
        is MovieDraft -> Unit
        is SeriesDraft -> {
            StepperRow(
                StepperLabels.SEASON, draft.season,
                onDecrease = { onDraftChange(draft.stepSeason(up = false)) },
                onIncrease = { onDraftChange(draft.stepSeason(up = true)) },
                onClear = { onDraftChange(draft.copy(season = null)) },
            )
            StepperRow(
                StepperLabels.EPISODE, draft.episode,
                onDecrease = { onDraftChange(draft.stepEpisode(up = false)) },
                onIncrease = { onDraftChange(draft.stepEpisode(up = true)) },
                onClear = { onDraftChange(draft.copy(episode = null)) },
            )
        }
        is MangaDraft -> {
            StepperRow(
                StepperLabels.VOLUME, draft.volume,
                onDecrease = { onDraftChange(draft.stepVolume(up = false)) },
                onIncrease = { onDraftChange(draft.stepVolume(up = true)) },
                onClear = { onDraftChange(draft.copy(volume = null)) },
            )
            StepperRow(
                StepperLabels.CHAPTER, draft.chapter,
                onDecrease = { onDraftChange(draft.stepChapter(up = false)) },
                onIncrease = { onDraftChange(draft.stepChapter(up = true)) },
                onClear = { onDraftChange(draft.copy(chapter = null)) },
            )
            StepperRow(
                StepperLabels.PAGE, draft.page,
                onDecrease = { onDraftChange(draft.stepPage(up = false)) },
                onIncrease = { onDraftChange(draft.stepPage(up = true)) },
                onClear = { onDraftChange(draft.copy(page = null)) },
            )
        }
    }
}

internal enum class StepperLabels(
    @param:StringRes val label: Int,
    @param:StringRes val decrease: Int,
    @param:StringRes val increase: Int,
    @param:StringRes val clear: Int,
) {
    SEASON(R.string.field_season, R.string.season_decrease, R.string.season_increase, R.string.season_clear),
    EPISODE(R.string.field_episode, R.string.episode_decrease, R.string.episode_increase, R.string.episode_clear),
    VOLUME(R.string.field_volume, R.string.volume_decrease, R.string.volume_increase, R.string.volume_clear),
    CHAPTER(R.string.field_chapter, R.string.chapter_decrease, R.string.chapter_increase, R.string.chapter_clear),
    PAGE(R.string.field_page, R.string.page_decrease, R.string.page_increase, R.string.page_clear),
}

/** One row of the grouped progress card: label, −, value, +, clear. */
@Composable
private fun StepperRow(
    labels: StepperLabels,
    value: Int?,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onClear: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(labels.label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            RoundButton(R.drawable.ic_remove, stringResource(labels.decrease), onDecrease)
            Text(
                value?.toString() ?: stringResource(R.string.value_none),
                style = MaterialTheme.typography.numberTile,
                color = if (value == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 56.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
            RoundButton(R.drawable.ic_add, stringResource(labels.increase), onIncrease)
            ClearButton(stringResource(labels.clear), onClear)
        }
    }
}

@Composable
private fun RoundButton(icon: Int, description: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.size(44.dp),
    ) {
        Icon(painterResource(icon), contentDescription = description, modifier = Modifier.size(20.dp))
    }
}

/** The small "×" at the end of a progress row. */
@Composable
internal fun ClearButton(description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(
            painterResource(R.drawable.ic_close),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
