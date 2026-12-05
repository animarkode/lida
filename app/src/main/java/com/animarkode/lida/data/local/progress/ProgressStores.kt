package com.animarkode.lida.data.local.progress

import com.animarkode.lida.data.local.AppDatabase
import com.animarkode.lida.data.model.enums.Kind

/** The one place a new kind registers its progress store. */
fun AppDatabase.progressStores(): Map<Kind, ProgressStore> = Kind.entries.associateWith { kind ->
    when (kind) {
        Kind.MOVIE -> MovieProgressStore(movieProgressDao())
        Kind.SERIES -> SeriesProgressStore(seriesProgressDao())
        Kind.MANGA -> MangaProgressStore(mangaProgressDao())
    }
}
