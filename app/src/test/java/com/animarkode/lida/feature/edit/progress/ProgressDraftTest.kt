package com.animarkode.lida.feature.edit.progress

import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressDraftTest {
    @Test
    fun mangaDraft_toProgress_keepsAllThree() {
        val progress = MangaDraft(volume = 2, chapter = 15, page = 12).toProgress(stored = null)
        assertEquals(MangaProgress(volume = 2, chapter = 15, page = 12), progress)
    }

    @Test
    fun mangaProgress_toDraft_keepsAllThree() {
        assertEquals(MangaDraft(volume = 2, chapter = 15, page = 12), MangaProgress(2, 15, 12).toDraft())
    }

    @Test
    fun seriesDraft_toProgress_keepsStoredTimestampFormat() {
        val stored = SeriesProgress(season = 1, episode = 3, timestamp = "5:07")
        val progress = stored.toDraft().toProgress(stored)
        assertEquals(SeriesProgress(season = 1, episode = 3, timestamp = "5:07"), progress)
    }

    @Test
    fun seriesDraft_toProgress_keepsLeadingZeroFormat() {
        val stored = SeriesProgress(timestamp = "01:05")
        assertEquals("01:05", (stored.toDraft().toProgress(stored) as SeriesProgress).timestamp)
    }

    @Test
    fun seriesDraft_toProgress_changedTimeIsFormattedCanonically() {
        val stored = SeriesProgress(timestamp = "01:05")
        val progress = SeriesDraft(season = null, episode = null, timestampSeconds = 125).toProgress(stored)
        assertEquals(SeriesProgress(timestamp = "2:05"), progress)
    }

    @Test
    fun movieDraft_toProgress_keepsStoredTimestampFormat() {
        val stored = MovieProgress(timestamp = "01:05")
        assertEquals(stored, stored.toDraft().toProgress(stored))
    }

    @Test
    fun seriesProgress_toDraft_parsesTimestamp() {
        assertEquals(
            SeriesDraft(season = 1, episode = 3, timestampSeconds = 4360),
            SeriesProgress(season = 1, episode = 3, timestamp = "1:12:40").toDraft(),
        )
    }

    @Test
    fun seriesDraft_withTime_replacesOnlyTheTime() {
        val draft = SeriesDraft(season = 2, episode = 5, timestampSeconds = null)
        assertEquals(SeriesDraft(2, 5, 90), draft.withTime(90))
    }

    @Test
    fun stepDown_onNull_staysNull() {
        val unset: Int? = null
        assertNull(unset.stepDown())
    }

    @Test
    fun stepDown_floorsAt1() {
        assertEquals(1, 1.stepDown())
        assertEquals(4, 5.stepDown())
    }

    @Test
    fun stepUp_onNull_is1() {
        val unset: Int? = null
        assertEquals(1, unset.stepUp())
        assertEquals(6, 5.stepUp())
    }

    @Test
    fun series_seasonStep_restartsAtEpisode1AndClearsTime() {
        assertEquals(SeriesDraft(3, 1, null), SeriesDraft(2, 7, 100).stepSeason(up = true))
        assertEquals(SeriesDraft(1, 1, null), SeriesDraft(2, 7, 100).stepSeason(up = false))
        assertEquals(SeriesDraft(1, 7, 100), SeriesDraft(1, 7, 100).stepSeason(up = false))
    }

    @Test
    fun series_episodeStep_clearsTime() {
        assertEquals(SeriesDraft(2, 8, null), SeriesDraft(2, 7, 100).stepEpisode(up = true))
        assertEquals(SeriesDraft(2, 1, 100), SeriesDraft(2, 1, 100).stepEpisode(up = false))
    }

    @Test
    fun manga_chapterStep_clearsPage() {
        assertEquals(MangaDraft(2, 16, null), MangaDraft(2, 15, 12).stepChapter(up = true))
        assertEquals(MangaDraft(3, 15, 12), MangaDraft(2, 15, 12).stepVolume(up = true))
        assertEquals(MangaDraft(2, 15, 13), MangaDraft(2, 15, 12).stepPage(up = true))
    }
}
