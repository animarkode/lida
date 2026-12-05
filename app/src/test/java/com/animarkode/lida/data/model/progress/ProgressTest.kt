package com.animarkode.lida.data.model.progress

import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressTest {

    @Test
    fun series_advanced_bumpsEpisodeAndClearsTimestamp() {
        assertEquals(
            Advance(SeriesProgress(2, 6, null), EventType.EPISODE_WATCHED),
            SeriesProgress(2, 5, "12:00").advanced(),
        )
    }

    @Test
    fun series_advanced_fromEmpty_startsAtSeason1Episode1() {
        assertEquals(SeriesProgress(1, 1, null), SeriesProgress().advanced().progress)
    }

    @Test
    fun manga_advanced_bumpsChapterAndClearsPage() {
        assertEquals(
            Advance(MangaProgress(3, 21, null), EventType.CHAPTER_READ),
            MangaProgress(3, 20, 14).advanced(),
        )
    }

    @Test
    fun manga_advanced_fromEmpty_startsAtVolume1Chapter1() {
        assertEquals(MangaProgress(1, 1, null), MangaProgress().advanced().progress)
    }

    @Test
    fun movie_advanced_isNull() {
        assertNull(MovieProgress("1:00:00").advanced())
    }

    @Test
    fun timedKinds_exposeTheirTimestamp() {
        val timed: List<TimedProgress> = listOf(MovieProgress("1:00:00"), SeriesProgress(timestamp = "24:10"))
        assertEquals(listOf("1:00:00", "24:10"), timed.map { it.timestamp })
    }

    @Test
    fun emptyProgress_matchesKind() {
        Kind.entries.forEach { assertEquals(it, it.emptyProgress().kind) }
    }
}
