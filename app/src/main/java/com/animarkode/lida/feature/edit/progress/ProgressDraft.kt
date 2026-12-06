package com.animarkode.lida.feature.edit.progress

import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.Progress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.data.model.progress.TimedProgress
import com.animarkode.lida.feature.edit.formatTimestamp
import com.animarkode.lida.feature.edit.parseTimestamp

/** The progress values being edited in the form, one shape per kind. */
sealed interface ProgressDraft {
    val kind: Kind

    /** The progress to save; [stored] is the item's saved progress, used to keep its timestamp format. */
    fun toProgress(stored: Progress?): Progress
}

/** A draft with a video timecode, edited by the shared timecode section. */
interface TimedDraft {
    val timestampSeconds: Int?

    fun withTime(seconds: Int?): ProgressDraft
}

data class MovieDraft(override val timestampSeconds: Int?) : ProgressDraft, TimedDraft {
    override val kind: Kind get() = Kind.MOVIE

    override fun withTime(seconds: Int?) = copy(timestampSeconds = seconds)

    override fun toProgress(stored: Progress?) =
        MovieProgress(timestamp = keepStoredFormat(stored.storedTimestamp(), timestampSeconds))
}

data class SeriesDraft(val season: Int?, val episode: Int?, override val timestampSeconds: Int?) : ProgressDraft, TimedDraft {
    override val kind: Kind get() = Kind.SERIES

    override fun withTime(seconds: Int?) = copy(timestampSeconds = seconds)

    /** A new season starts at episode 1 with no timecode. */
    fun stepSeason(up: Boolean): SeriesDraft {
        val next = season.step(up)
        return if (next == season) this else SeriesDraft(season = next, episode = 1, timestampSeconds = null)
    }

    /** A new episode starts with no timecode. */
    fun stepEpisode(up: Boolean): SeriesDraft {
        val next = episode.step(up)
        return if (next == episode) this else copy(episode = next, timestampSeconds = null)
    }

    override fun toProgress(stored: Progress?) = SeriesProgress(
        season = season,
        episode = episode,
        timestamp = keepStoredFormat(stored.storedTimestamp(), timestampSeconds),
    )
}

data class MangaDraft(val volume: Int?, val chapter: Int?, val page: Int?) : ProgressDraft {
    override val kind: Kind get() = Kind.MANGA

    fun stepVolume(up: Boolean) = copy(volume = volume.step(up))

    /** A new chapter starts at no page. */
    fun stepChapter(up: Boolean): MangaDraft {
        val next = chapter.step(up)
        return if (next == chapter) this else copy(chapter = next, page = null)
    }

    fun stepPage(up: Boolean) = copy(page = page.step(up))

    override fun toProgress(stored: Progress?) = MangaProgress(volume = volume, chapter = chapter, page = page)
}

fun Progress.toDraft(): ProgressDraft = when (this) {
    is MovieProgress -> MovieDraft(timestamp?.let(::parseTimestamp))
    is SeriesProgress -> SeriesDraft(season, episode, timestamp?.let(::parseTimestamp))
    is MangaProgress -> MangaDraft(volume, chapter, page)
}

/** Stepper "+": unset becomes 1. */
fun Int?.stepUp(): Int = (this ?: 0) + 1

/** Stepper "−": never below 1; unset stays unset. */
fun Int?.stepDown(): Int? = this?.let { maxOf(1, it - 1) }

private fun Int?.step(up: Boolean): Int? = if (up) stepUp() else stepDown()

/** Where a new item starts: the first episode or chapter, no timecode. */
fun Kind.startDraft(): ProgressDraft = when (this) {
    Kind.MOVIE -> MovieDraft(timestampSeconds = null)
    Kind.SERIES -> SeriesDraft(season = 1, episode = 1, timestampSeconds = null)
    Kind.MANGA -> MangaDraft(volume = 1, chapter = 1, page = null)
}

/** The stored timecode text, kept across a series/movie switch; null for kinds without one. */
private fun Progress?.storedTimestamp(): String? = (this as? TimedProgress)?.timestamp

/** Keeps the stored string while the time is unchanged (so "01:05" is not rewritten as "1:05"). */
private fun keepStoredFormat(stored: String?, seconds: Int?): String? =
    if (stored != null && seconds != null && parseTimestamp(stored) == seconds) stored
    else seconds?.let(::formatTimestamp)
