package com.animarkode.lida.feature.edit.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.feature.edit.Stepper

/** Volume and chapter steppers side by side, page below; manga has no timecode. */
@Composable
internal fun MangaProgressEditor(
    draft: MangaDraft,
    onDraftChange: (MangaDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stepper(
                label = R.string.field_volume,
                value = draft.volume,
                decreaseLabel = R.string.volume_decrease,
                increaseLabel = R.string.volume_increase,
                onDecrease = { onDraftChange(draft.copy(volume = draft.volume.stepDown())) },
                onIncrease = { onDraftChange(draft.copy(volume = draft.volume.stepUp())) },
                modifier = Modifier.weight(1f),
            )
            Stepper(
                label = R.string.field_chapter,
                value = draft.chapter,
                decreaseLabel = R.string.chapter_decrease,
                increaseLabel = R.string.chapter_increase,
                onDecrease = { onDraftChange(draft.copy(chapter = draft.chapter.stepDown())) },
                onIncrease = { onDraftChange(draft.copy(chapter = draft.chapter.stepUp())) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stepper(
                label = R.string.field_page,
                value = draft.page,
                decreaseLabel = R.string.page_decrease,
                increaseLabel = R.string.page_increase,
                onDecrease = { onDraftChange(draft.copy(page = draft.page.stepDown())) },
                onIncrease = { onDraftChange(draft.copy(page = draft.page.stepUp())) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.weight(1f))
        }
    }
}
