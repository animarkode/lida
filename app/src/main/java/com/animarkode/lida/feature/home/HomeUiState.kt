package com.animarkode.lida.feature.home

import com.animarkode.lida.data.model.WatchItem

/** Counts for the current calendar month. */
data class MonthStats(
    /** Episodes marked watched. */
    val episodes: Int = 0,
    /** Manga chapters marked read. */
    val chapters: Int = 0,
    /** Titles (movies and series) finished. */
    val finished: Int = 0,
    /** The part of [finished] that are movies. */
    val movies: Int = 0,
)

data class HomeUiState(
    /** The most recently updated WATCHING item, or null when nothing is being watched. */
    val hero: WatchItem? = null,
    /** The other WATCHING items, most recently updated first. */
    val upNext: List<WatchItem> = emptyList(),
    val stats: MonthStats = MonthStats(),
    val isLoading: Boolean = true,
)
