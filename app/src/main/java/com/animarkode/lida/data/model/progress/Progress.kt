package com.animarkode.lida.data.model.progress

import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind

sealed interface Progress {
    val kind: Kind

    /** The progress after one more unit (episode, chapter), or null when the kind has no such step. */
    fun advanced(): Advance?
}

data class Advance(val progress: Progress, val event: EventType)

fun Kind.emptyProgress(): Progress = when (this) {
    Kind.MOVIE -> MovieProgress()
    Kind.SERIES -> SeriesProgress()
    Kind.MANGA -> MangaProgress()
}
