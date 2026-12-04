package com.animarkode.lida.feature.details

import com.animarkode.lida.data.model.WatchItem

sealed interface DetailsUiState {
    /** Before the repository has answered. */
    data object Loading : DetailsUiState

    data class Content(val item: WatchItem) : DetailsUiState

    /** The item was deleted or the id is unknown. */
    data object Missing : DetailsUiState
}
