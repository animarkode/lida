package com.animarkode.lida.ui.kind

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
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
    fun everyKind_hasDistinctLabels() {
        val labels = Kind.entries.map { it.ui().label }
        assertEquals(labels.size, labels.distinct().size)
    }
}
