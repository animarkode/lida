package com.animarkode.lida.ui.kind

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.progress.Progress

/** One chip of a progress line: "S 3", "E 7", a clock and "24:10". */
data class Segment(val prefix: String, val value: String, val isTime: Boolean = false)

/** One labelled value of the hero card: "Season" over "3". */
data class Tile(@param:StringRes val label: Int, val value: String)

/** How one [Kind] presents itself and its progress. Screens use this and never branch on the kind. */
interface KindUi {
    /** Singular name, e.g. "Movie" (chips, add menu). */
    @get:StringRes val label: Int

    /** Plural name, e.g. "Movies" (Home tabs). */
    @get:StringRes val tabLabel: Int

    @get:DrawableRes val icon: Int

    /** "Add movie": the Home add button. */
    @get:StringRes val addLabel: Int

    /** "New movie": the add sheet heading. */
    @get:StringRes val newTitle: Int

    /** Example title in the add sheet. */
    @get:StringRes val titleHint: Int

    /** Name of the in-progress status: "Watching" or "Reading". */
    @get:StringRes val activeStatus: Int

    /** Home heading: "Continue watching" or "Continue reading". */
    @get:StringRes val continueHeading: Int

    /** Home list heading: "Also watching" or "Also reading". */
    @get:StringRes val alsoHeading: Int

    /** False for kinds that are not watched on a platform (manga). */
    val hasPlatform: Boolean get() = true

    /** The compact progress line of list rows. */
    @Composable fun segments(progress: Progress): List<Segment>

    /** The values of the hero card. */
    fun tiles(progress: Progress): List<Tile>

    /** One-line position, e.g. "S3 E7, 24:10", for "Was …" in the edit sheet. */
    @Composable fun position(progress: Progress): String
}

fun Kind.ui(): KindUi = when (this) {
    Kind.MOVIE -> MovieUi
    Kind.SERIES -> SeriesUi
    Kind.MANGA -> MangaUi
}

internal fun Int?.orDash(): String = this?.toString() ?: "–"
