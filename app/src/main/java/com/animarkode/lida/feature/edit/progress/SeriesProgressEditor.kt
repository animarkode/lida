package com.animarkode.lida.feature.edit.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.feature.edit.Stepper
import com.animarkode.lida.feature.edit.TimecodeField
import com.animarkode.lida.feature.edit.TimecodeSection

/** Season and episode steppers above the timecode. */
@Composable
internal fun SeriesProgressEditor(
    draft: SeriesDraft,
    onDraftChange: (SeriesDraft) -> Unit,
    onTimeShift: (Int) -> Unit,
    onTimeFieldChange: (TimecodeField, String) -> Unit,
    onTimeClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stepper(
                label = R.string.field_season,
                value = draft.season,
                decreaseLabel = R.string.season_decrease,
                increaseLabel = R.string.season_increase,
                onDecrease = { onDraftChange(draft.copy(season = draft.season.stepDown())) },
                onIncrease = { onDraftChange(draft.copy(season = draft.season.stepUp())) },
                modifier = Modifier.weight(1f),
            )
            Stepper(
                label = R.string.field_episode,
                value = draft.episode,
                decreaseLabel = R.string.episode_decrease,
                increaseLabel = R.string.episode_increase,
                onDecrease = { onDraftChange(draft.copy(episode = draft.episode.stepDown())) },
                onIncrease = { onDraftChange(draft.copy(episode = draft.episode.stepUp())) },
                modifier = Modifier.weight(1f),
            )
        }
        TimecodeSection(draft.timestampSeconds, onTimeShift, onTimeFieldChange, onTimeClear)
    }
}
