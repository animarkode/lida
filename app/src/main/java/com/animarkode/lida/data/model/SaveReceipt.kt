package com.animarkode.lida.data.model

/** What one save changed, so it can be undone: the item as it was (null for a new item) and the events written. */
data class SaveReceipt(
    val itemId: String,
    val previous: WatchItem?,
    val eventIds: List<String>,
)
