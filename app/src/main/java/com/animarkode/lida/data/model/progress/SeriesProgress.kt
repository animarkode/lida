package com.animarkode.lida.data.model.progress

import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind

data class SeriesProgress(
    val season: Int? = null,
    val episode: Int? = null,
    override val timestamp: String? = null,
) : Progress, TimedProgress {
    override val kind: Kind get() = Kind.SERIES

    override fun advanced(): Advance = Advance(
        SeriesProgress(season = season ?: 1, episode = (episode ?: 0) + 1, timestamp = null),
        EventType.EPISODE_WATCHED,
    )
}
