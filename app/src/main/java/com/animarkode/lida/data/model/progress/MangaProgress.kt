package com.animarkode.lida.data.model.progress

import com.animarkode.lida.data.model.enums.Kind

data class MangaProgress(
    val volume: Int? = null,
    val chapter: Int? = null,
    val page: Int? = null,
) : Progress {
    override val kind: Kind get() = Kind.MANGA
}
