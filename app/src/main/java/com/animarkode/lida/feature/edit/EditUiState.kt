package com.animarkode.lida.feature.edit

import com.animarkode.lida.data.model.Kind
import com.animarkode.lida.data.model.Status

data class EditUiState(
    val isNew: Boolean = true,
    val title: String = "",
    val kind: Kind = Kind.SERIES,
    val status: Status = Status.WATCHING,
    val season: Int? = null,
    val episode: Int? = null,
    val timestampSeconds: Int? = null,
    val titleError: Boolean = false,
    val isSaved: Boolean = false,
)
