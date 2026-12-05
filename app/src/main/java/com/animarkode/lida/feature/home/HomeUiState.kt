package com.animarkode.lida.feature.home

import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.Kind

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
    val isLoading: Boolean = true,
) {
    fun tab(kind: Kind): HomeTab = tabs[kind] ?: HomeTab()
}
