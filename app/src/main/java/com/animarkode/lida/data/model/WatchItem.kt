package com.animarkode.lida.data.model

import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.progress.Progress
import java.util.UUID

data class WatchItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val tmdbId: Int? = null,
    val status: Status = Status.WATCHING,
    val progress: Progress,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val platform: String? = null,
    /** 1-5, null = unrated. */
    val rating: Int? = null,
    val notes: String? = null,
) {
    val kind: Kind get() = progress.kind
}
