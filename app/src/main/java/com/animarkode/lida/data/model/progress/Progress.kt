package com.animarkode.lida.data.model.progress

import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind

sealed interface Progress {
    val kind: Kind
}

fun Kind.emptyProgress(): Progress = when (this) {
    Kind.MOVIE -> MovieProgress()
    Kind.SERIES -> SeriesProgress()
    Kind.MANGA -> MangaProgress()
}

/** [count] units of [type] (episodes, chapters) gained by moving forward. */
data class Gain(val type: EventType, val count: Int)

/**
 * The units gained since [before], or null when nothing moved forward, the kinds differ, or the kind has no units.
 *
 * Series: within a season the episode delta; in a later season the new episode number (S2E10 → S3E1 is one,
 * the tenth episode just watched). Manga: the chapter delta (chapters are numbered across volumes).
 */
fun Progress.gainedSince(before: Progress): Gain? {
    val count = when {
        this is SeriesProgress && before is SeriesProgress -> episodesSince(before)
        this is MangaProgress && before is MangaProgress -> (chapter ?: return null) - (before.chapter ?: 0)
        else -> return null
    }
    val type = if (this is SeriesProgress) EventType.EPISODE_WATCHED else EventType.CHAPTER_READ
    return if (count > 0) Gain(type, count) else null
}

private fun SeriesProgress.episodesSince(before: SeriesProgress): Int {
    val episode = episode ?: return 0
    val season = season ?: 1
    val beforeSeason = before.season ?: season
    return when {
        season == beforeSeason -> episode - (before.episode ?: 0)
        season > beforeSeason -> episode
        else -> 0
    }
}
