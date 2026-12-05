package com.animarkode.lida.feature.list

import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem

data class ListUiState(
    /** Items already filtered by [filter]. */
    val items: List<WatchItem> = emptyList(),
    val filter: Status = Status.WATCHING,
    val counts: Map<Status, Int> = emptyMap(),
    /** True when there are no items at all (any status) and loading has finished. */
    val isEmptyLibrary: Boolean = false,
    val isLoading: Boolean = true,
)
