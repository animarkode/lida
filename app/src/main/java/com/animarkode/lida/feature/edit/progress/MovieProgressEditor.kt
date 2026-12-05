package com.animarkode.lida.feature.edit.progress

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animarkode.lida.feature.edit.TimecodeField
import com.animarkode.lida.feature.edit.TimecodeSection

/** A movie has only a timecode. */
@Composable
internal fun MovieProgressEditor(
    draft: MovieDraft,
    onTimeShift: (Int) -> Unit,
    onTimeFieldChange: (TimecodeField, String) -> Unit,
    onTimeClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TimecodeSection(draft.timestampSeconds, onTimeShift, onTimeFieldChange, onTimeClear, modifier)
}
