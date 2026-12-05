package com.animarkode.lida.feature.list

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.ui.theme.LidaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun str(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun show(
        state: ListUiState,
        onAdd: (Kind) -> Unit = {},
        onIncrement: (String) -> Unit = {},
        onFilterChange: (Status) -> Unit = {},
    ) = composeRule.setContent {
        LidaTheme {
            ListContent(
                state = state,
                onAdd = onAdd,
                onOpen = {},
                onIncrement = onIncrement,
                onFilterChange = onFilterChange,
            )
        }
    }

    private fun stateOf(vararg items: WatchItem, filter: Status = Status.WATCHING) = ListUiState(
        items = items.filter { it.status == filter },
        filter = filter,
        counts = Status.entries.associateWith { s -> items.count { it.status == s } },
        isEmptyLibrary = items.isEmpty(),
        isLoading = false,
    )

    @Test
    fun emptyState_showsHint_andAddButtonCallsBack() {
        val added = mutableListOf<Kind>()
        show(stateOf(), onAdd = { added += it })

        composeRule.onNodeWithText(str(R.string.empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.empty_hint)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.filter_watching)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.add_title)).performClick()
        composeRule.onNodeWithText(str(R.string.kind_manga)).performClick()
        assertEquals(listOf(Kind.MANGA), added)
    }

    @Test
    fun emptyFilter_inNonEmptyLibrary_showsShortLine() {
        val planned = WatchItem(title = "Dune", progress = MovieProgress(), status = Status.PLANNED, updatedAt = 1)
        show(stateOf(planned, filter = Status.WATCHING))

        composeRule.onNodeWithText(str(R.string.empty_filter_watching)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.empty_title)).assertDoesNotExist()
    }

    @Test
    fun chips_showLabelsWithCounts_andSelectionCallsBack() {
        val items = arrayOf(
            WatchItem(title = "A", progress = MovieProgress(), status = Status.WATCHING, updatedAt = 1),
            WatchItem(title = "B", progress = MovieProgress(), status = Status.PLANNED, updatedAt = 1),
            WatchItem(title = "C", progress = MovieProgress(), status = Status.PLANNED, updatedAt = 1),
        )
        var picked: Status? = null
        show(stateOf(*items), onFilterChange = { picked = it })

        composeRule.onNode(hasText(str(R.string.filter_watching)) and hasText("1")).assertIsSelected()
        composeRule.onNode(hasText(str(R.string.filter_planned)) and hasText("2")).assertIsDisplayed()
        composeRule.onNode(hasText(str(R.string.filter_finished)) and hasText("0")).assertIsDisplayed()

        composeRule.onNodeWithText(str(R.string.filter_planned)).performClick()
        assertEquals(Status.PLANNED, picked)
    }

    @Test
    fun fab_callsOnAdd() {
        val added = mutableListOf<Kind>()
        val item = WatchItem(title = "A", progress = MovieProgress(), updatedAt = 1)
        show(stateOf(item), onAdd = { added += it })

        composeRule.onNodeWithText(str(R.string.add_title)).performClick()
        composeRule.onNodeWithText(str(R.string.kind_manga)).performClick()
        assertEquals(listOf(Kind.MANGA), added)
    }

    @Test
    fun seriesCard_incrementButtonCallsBack() {
        val item = WatchItem(title = "Severance", progress = SeriesProgress(season = 2, episode = 5), updatedAt = 1)
        var clicked: String? = null
        show(stateOf(item), onIncrement = { clicked = it })

        composeRule.onNodeWithText("S2 · E5").assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.watched_episode, 5)).performClick()
        assertEquals(item.id, clicked)
    }

    @Test
    fun incrementingEpisode_animatesCounterThenSettlesOnNewValue() {
        val item = WatchItem(title = "Severance", progress = SeriesProgress(season = 2, episode = 5), updatedAt = 1)
        val state = mutableStateOf(stateOf(item))
        composeRule.setContent {
            LidaTheme {
                ListContent(
                    state = state.value,
                    onAdd = {},
                    onOpen = {},
                    onIncrement = { state.value = stateOf(item.copy(progress = SeriesProgress(season = 2, episode = 6))) },
                    onFilterChange = {},
                )
            }
        }
        composeRule.onNodeWithText("S2 · E5").assertIsDisplayed()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText(str(R.string.watched_episode, 5)).performClick()
        composeRule.mainClock.advanceTimeBy(50)
        // Mid-transition the outgoing and the incoming counter are both composed.
        composeRule.onNodeWithText("S2 · E5").assertExists()
        composeRule.onNodeWithText("S2 · E6").assertExists()

        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.onNodeWithText("S2 · E5").assertDoesNotExist()
        composeRule.onNodeWithText("S2 · E6").assertIsDisplayed()
    }

    @Test
    fun unstartedSeries_showsStartButton() {
        val item = WatchItem(title = "Shogun", progress = SeriesProgress(), updatedAt = 1)
        show(stateOf(item))

        composeRule.onNodeWithText(str(R.string.start_episode)).assertIsDisplayed()
    }

    @Test
    fun metaLine_showsKindAndPlatform() {
        val item = WatchItem(title = "Dune", progress = MovieProgress(), platform = "Max", updatedAt = 1)
        show(stateOf(item))

        composeRule.onNode(hasText("${str(R.string.kind_movie)} · Max", substring = true)).assertIsDisplayed()
    }

    @Test
    fun movieCard_hasNoIncrementButton() {
        val item = WatchItem(title = "Dune", progress = MovieProgress(timestamp = "1:23:45"), updatedAt = 1)
        show(stateOf(item))

        composeRule.onNodeWithText("1:23:45").assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.start_episode)).assertDoesNotExist()
    }

    @Test
    fun plannedAndFinishedSeries_haveNoButton() {
        val planned = WatchItem(title = "P", progress = SeriesProgress(episode = 2), status = Status.PLANNED, updatedAt = 1)
        show(stateOf(planned, filter = Status.PLANNED))
        composeRule.onNodeWithText(str(R.string.watched_episode, 2)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.start_episode)).assertDoesNotExist()
    }

    @Test
    fun finishedSeries_hasNoButton() {
        val finished = WatchItem(title = "F", progress = SeriesProgress(episode = 5), status = Status.FINISHED, updatedAt = 1)
        show(stateOf(finished, filter = Status.FINISHED))
        composeRule.onNodeWithText(str(R.string.watched_episode, 5)).assertDoesNotExist()
    }

    @Test
    fun finishedRatedCard_describesRating() {
        val item = WatchItem(title = "Chernobyl", progress = SeriesProgress(), status = Status.FINISHED, rating = 4, updatedAt = 1)
        show(stateOf(item, filter = Status.FINISHED))

        composeRule.onNodeWithContentDescription(str(R.string.rated_stars, 4)).assertIsDisplayed()
    }

    @Test
    fun metaLine_omitsMissingPlatform_andShowsJustNowForFreshItem() {
        val item = WatchItem(title = "Dune", progress = MovieProgress(), platform = null, updatedAt = System.currentTimeMillis())
        show(stateOf(item))

        composeRule.onNodeWithText("${str(R.string.kind_movie)} · ${str(R.string.just_now)}").assertIsDisplayed()
    }

    @Test
    fun seriesWithoutEpisode_showsPlaceholderSeasonEpisode() {
        val item = WatchItem(title = "Shogun", progress = SeriesProgress(), updatedAt = 1)
        show(stateOf(item))

        composeRule.onNodeWithText(str(R.string.season_episode_empty)).assertIsDisplayed()
    }

    @Test
    fun finishedSeries_hasNoStartButton() {
        val finished = WatchItem(title = "F", progress = SeriesProgress(), status = Status.FINISHED, updatedAt = 1)
        show(stateOf(finished, filter = Status.FINISHED))
        composeRule.onNodeWithText(str(R.string.start_episode)).assertDoesNotExist()
    }

    @Test
    fun noStars_forUnratedFinished() {
        val item = WatchItem(title = "U", progress = MovieProgress(), status = Status.FINISHED, rating = null, updatedAt = 1)
        show(stateOf(item, filter = Status.FINISHED))
        (1..5).forEach { composeRule.onNodeWithContentDescription(str(R.string.rated_stars, it)).assertDoesNotExist() }
    }

    @Test
    fun noStars_forRatedButNotFinished() {
        val item = WatchItem(title = "W", progress = MovieProgress(), status = Status.WATCHING, rating = 4, updatedAt = 1)
        show(stateOf(item))
        composeRule.onNodeWithContentDescription(str(R.string.rated_stars, 4)).assertDoesNotExist()
    }
}
