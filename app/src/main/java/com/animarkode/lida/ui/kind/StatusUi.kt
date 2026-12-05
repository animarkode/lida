package com.animarkode.lida.ui.kind

import androidx.annotation.StringRes
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status

/** The status as the edit sheet names it: WATCHING reads "Reading" for manga. */
@StringRes
fun Status.label(kind: Kind): Int = when (this) {
    Status.WATCHING -> kind.ui().activeStatus
    Status.PLANNED -> R.string.status_planned
    Status.FINISHED -> R.string.status_finished
    Status.STOPPED -> R.string.status_stopped
}

/** The Library filter name, shared by every kind. */
@get:StringRes
val Status.filterLabel: Int
    get() = when (this) {
        Status.WATCHING -> R.string.filter_in_progress
        Status.PLANNED -> R.string.filter_planned
        Status.FINISHED -> R.string.filter_finished
        Status.STOPPED -> R.string.filter_stopped
    }

/** What an empty Library filter says. */
@get:StringRes
val Status.emptyFilterText: Int
    get() = when (this) {
        Status.WATCHING -> R.string.empty_filter_watching
        Status.PLANNED -> R.string.empty_filter_planned
        Status.FINISHED -> R.string.empty_filter_finished
        Status.STOPPED -> R.string.empty_filter_stopped
    }
