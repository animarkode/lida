package com.animarkode.lida.data.model.progress

import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind

data class MangaProgress(
    val volume: Int? = null,
    val chapter: Int? = null,
    val page: Int? = null,
) : Progress {
    override val kind: Kind get() = Kind.MANGA

    override fun advanced(): Advance = Advance(
        MangaProgress(volume = volume ?: 1, chapter = (chapter ?: 0) + 1, page = null),
        EventType.CHAPTER_READ,
    )
}
