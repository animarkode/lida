package com.animarkode.lida.feature.home

import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.Kind

/** Counts for the current calendar month. */
data class MonthStats(
    /** Episodes marked watched. */
    val episodes: Int = 0,
    /** Manga chapters marked read. */
    val chapters: Int = 0,
    /** Titles of every kind (movies, series and manga) finished. */
    val finished: Int = 0,
    /** The part of [finished] that are movies. */
    val movies: Int = 0,
)

/** What one Home tab shows: the WATCHING items of a single kind. */
data class HomeTab(
    /** The most recently updated WATCHING item of this kind, or null when none is being watched. */
    val hero: WatchItem? = null,
    /** The other WATCHING items of this kind, most recently updated first. */
    val upNext: List<WatchItem> = emptyList(),
)

data class HomeUiState(
    /** One entry for every [Kind]. */
    val tabs: Map<Kind, HomeTab> = Kind.entries.associateWith { HomeTab() },
    /** The tab Home opens on: the kind of the most recently updated WATCHING item, else [Kind.MOVIE]. */
    val initialKind: Kind = Kind.MOVIE,
    val stats: MonthStats = MonthStats(),
    val isLoading: Boolean = true,
) {
    fun tab(kind: Kind): HomeTab = tabs[kind] ?: HomeTab()
}
