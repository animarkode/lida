package com.animarkode.lida.ui.kind

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KindUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun s(id: Int) = context.getString(id)

    private fun <T> evaluate(block: @Composable () -> T): T {
        var result: T? = null
        composeRule.setContent { result = block() }
        composeRule.waitForIdle()
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    @Test
    fun series_segments_showSeasonEpisodeAndTime() {
        val segments = evaluate { Kind.SERIES.ui().segments(SeriesProgress(season = 3, episode = 7, timestamp = "24:10")) }
        assertEquals(
            listOf(
                Segment(s(R.string.segment_season), "3"),
                Segment(s(R.string.segment_episode), "7"),
                Segment("", "24:10", isTime = true),
            ),
            segments,
        )
    }

    @Test
    fun series_segments_withNothing_showDashes() {
        val segments = evaluate { Kind.SERIES.ui().segments(SeriesProgress()) }
        assertEquals(listOf("–", "–"), segments.map { it.value })
    }

    @Test
    fun series_position_joinsEpisodeAndTime() {
        val position = evaluate { Kind.SERIES.ui().position(SeriesProgress(season = 3, episode = 7, timestamp = "24:10")) }
        assertEquals("${s(R.string.segment_season)}3 ${s(R.string.segment_episode)}7, 24:10", position)
    }

    @Test
    fun series_tiles_areSeasonEpisodeStoppedAt() {
        val tiles = Kind.SERIES.ui().tiles(SeriesProgress(season = 3, episode = 7))
        assertEquals(
            listOf(Tile(R.string.field_season, "3"), Tile(R.string.field_episode, "7"), Tile(R.string.field_stopped_at, "–")),
            tiles,
        )
    }

    @Test
    fun manga_segments_showPageOnlyOnceSet() {
        val without = evaluate { Kind.MANGA.ui().segments(MangaProgress(volume = 2, chapter = 15)) }
        assertEquals(listOf("2", "15"), without.map { it.value })
    }

    @Test
    fun manga_position_includesPage() {
        val position = evaluate { Kind.MANGA.ui().position(MangaProgress(volume = 2, chapter = 15, page = 12)) }
        assertEquals(
            "${s(R.string.segment_volume)}2 ${s(R.string.segment_chapter)}15 ${s(R.string.segment_page)}12",
            position,
        )
    }

    @Test
    fun movie_segments_withoutTime_sayNotStarted() {
        val segments = evaluate { Kind.MOVIE.ui().segments(MovieProgress()) }
        assertEquals(listOf(Segment("", s(R.string.not_started))), segments)
    }

    @Test
    fun movie_position_isTimestamp() {
        val position = evaluate { Kind.MOVIE.ui().position(MovieProgress(timestamp = "1:12:40")) }
        assertEquals("1:12:40", position)
    }

    @Test
    fun onlyManga_hasNoPlatform() {
        assertFalse(Kind.MANGA.ui().hasPlatform)
        assertTrue(Kind.SERIES.ui().hasPlatform)
        assertTrue(Kind.MOVIE.ui().hasPlatform)
    }

    @Test
    fun everyKind_hasDistinctLabels() {
        val labels = Kind.entries.map { it.ui().label }
        assertEquals(labels.size, labels.distinct().size)
    }
}
