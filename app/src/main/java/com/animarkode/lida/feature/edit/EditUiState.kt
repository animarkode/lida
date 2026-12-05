package com.animarkode.lida.feature.edit

import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status

data class EditUiState(
    val isNew: Boolean = true,
    val title: String = "",
    val kind: Kind = Kind.SERIES,
    val status: Status = Status.WATCHING,
    val season: Int? = null,
    val episode: Int? = null,
    val timestampSeconds: Int? = null,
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
