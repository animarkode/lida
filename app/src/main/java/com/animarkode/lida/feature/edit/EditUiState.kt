package com.animarkode.lida.feature.edit

import com.animarkode.lida.data.model.SaveReceipt
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.feature.edit.progress.ProgressDraft
import com.animarkode.lida.feature.edit.progress.SeriesDraft

/** How the sheet ended; [receipt] lets the caller offer Undo. */
sealed interface EditResult {
    val title: String
    val receipt: SaveReceipt

    data class Added(override val title: String, override val receipt: SaveReceipt) : EditResult
    data class Updated(override val title: String, override val receipt: SaveReceipt) : EditResult
    data class Deleted(override val title: String, override val receipt: SaveReceipt) : EditResult
}

data class EditUiState(
    val isNew: Boolean = true,
    /** False while an existing item is still loading. */
    val isLoaded: Boolean = true,
    val title: String = "",
    val status: Status = Status.WATCHING,
    val draft: ProgressDraft = SeriesDraft(season = 1, episode = 1, timestampSeconds = null),
    /** What the timecode field shows, as typed digits (see [digitsToSeconds]). */
    val timeDigits: String = "",
    val platform: String = "",
    val notes: String = "",
    /** The stored values of an existing item, for "Was …" and Reset. */
    val originalDraft: ProgressDraft? = null,
    val originalStatus: Status? = null,
    val result: EditResult? = null,
) {
    /** An existing item whose progress or status differs from what is stored. */
    val changed: Boolean get() = !isNew && (draft != originalDraft || status != originalStatus)

    /** A new item needs a title; an existing one needs a change. */
    val canSave: Boolean get() = isLoaded && result == null && if (isNew) title.isNotBlank() else changed
}
