package com.animarkode.lida.feature.edit.progress

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animarkode.lida.feature.edit.TimecodeField

/** The progress part of the edit form, laid out for the kind of [draft]. */
@Composable
internal fun EditProgressSection(
    draft: ProgressDraft,
    onDraftChange: (ProgressDraft) -> Unit,
    onTimeShift: (Int) -> Unit,
    onTimeFieldChange: (TimecodeField, String) -> Unit,
    onTimeClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (draft) {
        is MovieDraft -> MovieProgressEditor(draft, onTimeShift, onTimeFieldChange, onTimeClear, modifier)
        is SeriesDraft -> SeriesProgressEditor(draft, onDraftChange, onTimeShift, onTimeFieldChange, onTimeClear, modifier)
        is MangaDraft -> MangaProgressEditor(draft, onDraftChange, modifier)
    }
}
