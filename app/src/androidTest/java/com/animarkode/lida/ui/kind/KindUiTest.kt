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
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KindUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun <T> evaluate(block: @Composable () -> T): T {
        var result: T? = null
        composeRule.setContent { result = block() }
        composeRule.waitForIdle()
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    @Test
    fun series_summary_showsSeasonAndEpisode() {
        val summary = evaluate { Kind.SERIES.ui().summary(SeriesProgress(season = 3, episode = 7)) }
        assertEquals(context.getString(R.string.season_episode, 3, 7), summary)
    }

    @Test
    fun series_summary_withoutEpisode_showsTimestamp() {
        val summary = evaluate { Kind.SERIES.ui().summary(SeriesProgress(timestamp = "0:12:00")) }
        assertEquals("0:12:00", summary)
    }

    @Test
    fun series_summary_withNothing_isNull() {
        val summary = evaluate { Kind.SERIES.ui().summary(SeriesProgress()) }
        assertNull(summary)
    }

    @Test
    fun series_counter_withoutEpisode_showsEmptyPlaceholder() {
        val counter = evaluate { Kind.SERIES.ui().counter(SeriesProgress(timestamp = "0:12:00")) }
        assertEquals(context.getString(R.string.season_episode_empty), counter)
    }

    @Test
    fun series_advanceLabel_namesCurrentEpisode() {
        val label = evaluate { Kind.SERIES.ui().advanceLabel(SeriesProgress(season = 3, episode = 7)) }
        assertEquals(context.getString(R.string.watched_episode, 7), label)
    }

    @Test
    fun movie_advanceLabel_isNull() {
        val label = evaluate { Kind.MOVIE.ui().advanceLabel(MovieProgress(timestamp = "1:12:40")) }
        assertNull(label)
    }

    @Test
    fun manga_summary_showsVolumeChapterPage() {
        val summary = evaluate { Kind.MANGA.ui().summary(MangaProgress(volume = 2, chapter = 15, page = 12)) }
        val expected = listOf(
            context.getString(R.string.volume_short, 2),
            context.getString(R.string.chapter_short, 15),
            context.getString(R.string.page_short, 12),
        ).joinToString(" · ")
        assertEquals(expected, summary)
    }

    @Test
    fun manga_summary_omitsEmptyParts() {
        val summary = evaluate { Kind.MANGA.ui().summary(MangaProgress(chapter = 15)) }
        assertEquals(context.getString(R.string.chapter_short, 15), summary)
    }

    @Test
    fun manga_summary_withNothing_isNull() {
        val summary = evaluate { Kind.MANGA.ui().summary(MangaProgress()) }
        assertNull(summary)
    }

    @Test
    fun manga_counter_withNothing_showsNotStarted() {
        val counter = evaluate { Kind.MANGA.ui().counter(MangaProgress()) }
        assertEquals(context.getString(R.string.manga_progress_empty), counter)
    }

    @Test
    fun manga_counter_showsVolumeAndChapterOnly() {
        val counter = evaluate { Kind.MANGA.ui().counter(MangaProgress(volume = 2, chapter = 15, page = 12)) }
        val expected = listOf(
            context.getString(R.string.volume_short, 2),
            context.getString(R.string.chapter_short, 15),
        ).joinToString(" · ")
        assertEquals(expected, counter)
    }

    @Test
    fun manga_counter_withOnlyPage_showsNotStarted() {
        val counter = evaluate { Kind.MANGA.ui().counter(MangaProgress(page = 12)) }
        assertEquals(context.getString(R.string.manga_progress_empty), counter)
    }

    @Test
    fun manga_position_showsPage() {
        val position = evaluate { Kind.MANGA.ui().position(MangaProgress(volume = 2, chapter = 15, page = 12)) }
        assertEquals(context.getString(R.string.page_short, 12), position)
    }

    @Test
    fun manga_position_withoutPage_isNull() {
        val position = evaluate { Kind.MANGA.ui().position(MangaProgress(volume = 2, chapter = 15)) }
        assertNull(position)
    }

    @Test
    fun manga_position_hasNoIcon() {
        assertNull(Kind.MANGA.ui().positionIcon)
    }

    @Test
    fun timedKinds_position_isTimestampWithClockIcon() {
        val positions = evaluate {
            listOf(
                Kind.MOVIE.ui().position(MovieProgress(timestamp = "1:12:40")),
                Kind.SERIES.ui().position(SeriesProgress(season = 1, episode = 2, timestamp = "24:10")),
            )
        }
        assertEquals(listOf("1:12:40", "24:10"), positions)
        assertEquals(R.drawable.ic_schedule, Kind.MOVIE.ui().positionIcon)
        assertEquals(R.drawable.ic_schedule, Kind.SERIES.ui().positionIcon)
    }

    @Test
    fun manga_advanceLabel_namesCurrentChapter() {
        val label = evaluate { Kind.MANGA.ui().advanceLabel(MangaProgress(volume = 2, chapter = 15)) }
        assertEquals(context.getString(R.string.read_chapter, 15), label)
    }

    @Test
    fun manga_advanceLabel_withoutChapter_offersStart() {
        val label = evaluate { Kind.MANGA.ui().advanceLabel(MangaProgress()) }
        assertEquals(context.getString(R.string.start_chapter), label)
    }

    @Test
    fun everyKind_hasDistinctLabels() {
        val labels = Kind.entries.map { it.ui().label }
        assertEquals(labels.size, labels.distinct().size)
    }
}
