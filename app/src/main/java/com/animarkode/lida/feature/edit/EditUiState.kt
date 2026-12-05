package com.animarkode.lida.feature.edit

import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.feature.edit.progress.ProgressDraft
import com.animarkode.lida.feature.edit.progress.SeriesDraft

data class EditUiState(
    val isNew: Boolean = true,
    val title: String = "",
    val status: Status = Status.WATCHING,
    val draft: ProgressDraft = SeriesDraft(season = null, episode = null, timestampSeconds = null),
    val platform: String = "",
    val rating: Int? = null,
    val notes: String = "",
    val titleError: Boolean = false,
    val platformError: Boolean = false,
    val isSaved: Boolean = false,
) {
    /** Number of fields currently flagged invalid; Save stays blocked while it is above zero. */
    val errorCount: Int get() = (if (titleError) 1 else 0) + (if (platformError) 1 else 0)
}
