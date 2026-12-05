package com.animarkode.lida.data.model.progress

import com.animarkode.lida.data.model.enums.Kind

data class MovieProgress(override val timestamp: String? = null) : Progress, TimedProgress {
    override val kind: Kind get() = Kind.MOVIE

    override fun advanced(): Advance? = null
}
