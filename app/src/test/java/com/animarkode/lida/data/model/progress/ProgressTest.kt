package com.animarkode.lida.data.model.progress

import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressTest {

    @Test
    fun timedKinds_exposeTheirTimestamp() {
        val timed: List<TimedProgress> = listOf(MovieProgress("1:00:00"), SeriesProgress(timestamp = "24:10"))
        assertEquals(listOf("1:00:00", "24:10"), timed.map { it.timestamp })
    }

    @Test
    fun emptyProgress_matchesKind() {
        Kind.entries.forEach { assertEquals(it, it.emptyProgress().kind) }
    }

    @Test
    fun series_gainedSince_sameSeason_countsEpisodeDelta() {
        assertEquals(Gain(EventType.EPISODE_WATCHED, 3), SeriesProgress(2, 8).gainedSince(SeriesProgress(2, 5)))
    }

    @Test
    fun series_gainedSince_nextSeason_countsNewEpisodeNumber() {
        assertEquals(Gain(EventType.EPISODE_WATCHED, 1), SeriesProgress(3, 1).gainedSince(SeriesProgress(2, 10)))
        assertEquals(Gain(EventType.EPISODE_WATCHED, 3), SeriesProgress(3, 3).gainedSince(SeriesProgress(2, 10)))
    }

    @Test
    fun series_gainedSince_fromUnset_countsFromZero() {
        assertEquals(Gain(EventType.EPISODE_WATCHED, 2), SeriesProgress(1, 2).gainedSince(SeriesProgress()))
    }

    @Test
    fun series_gainedSince_backwardsOrSameOrCleared_isNull() {
        assertNull(SeriesProgress(2, 4).gainedSince(SeriesProgress(2, 5)))
        assertNull(SeriesProgress(1, 9).gainedSince(SeriesProgress(2, 1)))
        assertNull(SeriesProgress(2, 5, "10:00").gainedSince(SeriesProgress(2, 5)))
        assertNull(SeriesProgress(2, null).gainedSince(SeriesProgress(2, 5)))
    }

    @Test
    fun manga_gainedSince_countsChapterDelta() {
        assertEquals(Gain(EventType.CHAPTER_READ, 4), MangaProgress(3, 24, 1).gainedSince(MangaProgress(2, 20, 9)))
        assertNull(MangaProgress(3, 20).gainedSince(MangaProgress(2, 20)))
    }

    @Test
    fun gainedSince_otherKindOrMovie_isNull() {
        assertNull(MovieProgress("1:00").gainedSince(MovieProgress()))
        assertNull(SeriesProgress(1, 3).gainedSince(MangaProgress(1, 1)))
    }
}
