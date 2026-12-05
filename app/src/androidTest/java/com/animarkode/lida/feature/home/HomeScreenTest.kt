package com.animarkode.lida.feature.home

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.ui.theme.LidaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun str(id: Int, vararg args: Any) = context.getString(id, *args)
    private fun plural(id: Int, n: Int) = context.resources.getQuantityString(id, n)

    private fun show(
        state: HomeUiState,
        onIncrement: (String) -> Unit = {},
        onOpen: (String) -> Unit = {},
        onAdd: (Kind) -> Unit = {},
    ) = composeRule.setContent {
        LidaTheme {
            HomeContent(state = state, onIncrement = onIncrement, onOpen = onOpen, onAdd = onAdd)
        }
    }

    private val hero = WatchItem(
        title = "Ted Lasso", progress = SeriesProgress(season = 3, episode = 7, timestamp = "24:10"),
        platform = "Apple TV+", updatedAt = System.currentTimeMillis(),
    )
    private val other = WatchItem(
        title = "Dune: Part Two", progress = MovieProgress(timestamp = "1:12:40"), platform = "Max",
        updatedAt = System.currentTimeMillis(),
    )

    @Test
    fun hero_showsFields_andButtonsCallBack() {
        var incremented: String? = null
        var opened: String? = null
        show(
            HomeUiState(hero = hero, isLoading = false),
            onIncrement = { incremented = it },
            onOpen = { opened = it },
        )

        composeRule.onNodeWithText("Ted Lasso").assertIsDisplayed()
        composeRule.onNodeWithText("Apple TV+").assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.season_episode, 3, 7)).assertIsDisplayed()
        composeRule.onNodeWithText("24:10").assertIsDisplayed()

        composeRule.onNodeWithText(str(R.string.watched_episode, 7)).performClick()
        assertEquals(hero.id, incremented)
        composeRule.onNodeWithText(str(R.string.home_details)).performClick()
        assertEquals(hero.id, opened)
    }

    @Test
    fun hero_withoutEpisode_offersStart() {
        show(HomeUiState(hero = hero.copy(progress = SeriesProgress(timestamp = "24:10")), isLoading = false))

        composeRule.onNodeWithText(str(R.string.start_episode)).assertIsDisplayed()
    }

    @Test
    fun hero_movie_hasNoIncrementButton() {
        show(HomeUiState(hero = other, isLoading = false))

        composeRule.onNodeWithText(str(R.string.start_episode)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.home_details)).assertIsDisplayed()
    }

    @Test
    fun upNext_tapOpensItem() {
        var opened: String? = null
        show(HomeUiState(hero = hero, upNext = listOf(other), isLoading = false), onOpen = { opened = it })

        composeRule.onNodeWithText(str(R.string.home_up_next)).assertIsDisplayed()
        composeRule.onNodeWithText("Dune: Part Two").performClick()
        assertEquals(other.id, opened)
    }

    @Test
    fun stats_useQuantityStringsFromResources() {
        show(HomeUiState(hero = hero, stats = MonthStats(episodes = 4, finished = 1, movies = 3), isLoading = false))

        composeRule.onNodeWithText(str(R.string.home_this_month)).assertIsDisplayed()
        // Each tile is one merged node, so TalkBack reads number and label together.
        composeRule.onNode(hasText("4") and hasText(plural(R.plurals.stat_episodes, 4))).assertIsDisplayed()
        composeRule.onNode(hasText("3") and hasText(plural(R.plurals.stat_movies, 3))).assertIsDisplayed()
        composeRule.onNode(hasText("1") and hasText(plural(R.plurals.stat_finished, 1))).assertIsDisplayed()
    }

    @Test
    fun mangaHero_readChapterButton_advances() {
        val manga = WatchItem(
            title = "Berserk", progress = MangaProgress(volume = 2, chapter = 15, page = 12), platform = "Paper",
            updatedAt = System.currentTimeMillis(),
        )
        var incremented: String? = null
        show(HomeUiState(hero = manga, isLoading = false), onIncrement = { incremented = it })

        composeRule.onNodeWithText(str(R.string.read_chapter, 15)).performClick()
        assertEquals(manga.id, incremented)
    }

    @Test
    fun stats_showsChaptersTile() {
        show(HomeUiState(hero = hero, stats = MonthStats(episodes = 4, chapters = 9, finished = 1, movies = 3), isLoading = false))

        composeRule.onNode(hasText("9") and hasText(plural(R.plurals.stat_chapters, 9))).assertIsDisplayed()
    }

    private fun isHeading(text: String) =
        hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun sectionTitles_areHeadings() {
        show(HomeUiState(hero = hero, upNext = listOf(other), isLoading = false))

        composeRule.onNode(isHeading(str(R.string.home_title))).assertIsDisplayed()
        composeRule.onNode(isHeading(str(R.string.home_up_next))).assertIsDisplayed()
        composeRule.onNode(isHeading(str(R.string.home_this_month))).assertIsDisplayed()
    }

    @Test
    fun loadingState_showsNothing() {
        show(HomeUiState(hero = hero, isLoading = true))

        composeRule.onNodeWithText(str(R.string.home_title)).assertDoesNotExist()
        composeRule.onNodeWithText("Ted Lasso").assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.home_empty_title)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(str(R.string.add_title)).assertDoesNotExist()
    }

    @Test
    fun fab_isAbsentWithoutHero() {
        show(HomeUiState(isLoading = false))

        composeRule.onNodeWithContentDescription(str(R.string.add_title)).assertDoesNotExist()
    }

    @Test
    fun emptyState_showsMessage_andAddCallsBack() {
        val added = mutableListOf<Kind>()
        show(HomeUiState(isLoading = false), onAdd = { added += it })

        composeRule.onNodeWithText(str(R.string.home_empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.add_title)).performClick()
        composeRule.onNodeWithText(str(R.string.kind_manga)).performClick()
        assertEquals(listOf(Kind.MANGA), added)
    }

    @Test
    fun fab_addsTitle_whenAnItemIsBeingWatched() {
        val added = mutableListOf<Kind>()
        show(HomeUiState(hero = hero, isLoading = false), onAdd = { added += it })

        composeRule.onNodeWithContentDescription(str(R.string.add_title)).performClick()
        composeRule.onNodeWithText(str(R.string.kind_manga)).performClick()
        assertEquals(listOf(Kind.MANGA), added)
    }
}
