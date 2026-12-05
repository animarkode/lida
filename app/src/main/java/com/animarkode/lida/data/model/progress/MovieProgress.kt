package com.animarkode.lida.data.model.progress

import com.animarkode.lida.data.model.enums.Kind

data class MovieProgress(val timestamp: String? = null) : Progress {
    override val kind: Kind get() = Kind.MOVIE

    override fun advanced(): Advance? = null
}
