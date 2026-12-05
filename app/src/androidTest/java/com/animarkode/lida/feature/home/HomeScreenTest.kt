package com.animarkode.lida.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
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
import com.animarkode.lida.ui.kind.ui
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

    /** A loaded state whose [kind] tab holds [hero] and [upNext]; that tab opens first. */
    private fun loaded(
        hero: WatchItem? = null,
        upNext: List<WatchItem> = emptyList(),
        kind: Kind = hero?.kind ?: Kind.MOVIE,
        stats: MonthStats = MonthStats(),
    ) = HomeUiState(
        tabs = Kind.entries.associateWith { HomeTab() } + (kind to HomeTab(hero, upNext)),
        initialKind = kind,
        stats = stats,
        isLoading = false,
    )

    private fun tab(kind: Kind) = hasText(str(kind.ui().tabLabel)) and hasClickAction()

    /** An option in the add-kind sheet; the Home tabs may carry the same text, so tabs are excluded. */
    private fun sheetOption(labelRes: Int) =
        hasText(str(labelRes)) and hasClickAction() and !SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    /** The pager keeps a neighbouring page in the tree off-screen; this keeps only the page in view. */
    private val onVisiblePage = SemanticsMatcher("is on the visible pager page") { !it.boundsInRoot.isEmpty }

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
            loaded(hero),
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
        show(loaded(hero.copy(progress = SeriesProgress(timestamp = "24:10"))))

        composeRule.onNodeWithText(str(R.string.start_episode)).assertIsDisplayed()
    }

    @Test
    fun hero_movie_hasNoIncrementButton() {
        show(loaded(other))

        composeRule.onNodeWithText(str(R.string.start_episode)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.home_details)).assertIsDisplayed()
    }

    @Test
    fun upNext_tapOpensItem() {
        var opened: String? = null
        show(loaded(hero, upNext = listOf(other)), onOpen = { opened = it })

        composeRule.onNodeWithText(str(R.string.home_up_next)).assertIsDisplayed()
        composeRule.onNodeWithText("Dune: Part Two").performClick()
        assertEquals(other.id, opened)
    }

    @Test
    fun stats_useQuantityStringsFromResources() {
        show(loaded(hero, stats = MonthStats(episodes = 4, finished = 1, movies = 3)))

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
        show(loaded(manga), onIncrement = { incremented = it })

        composeRule.onNodeWithText(str(R.string.read_chapter, 15)).performClick()
        assertEquals(manga.id, incremented)
    }

    @Test
    fun stats_showsChaptersTile() {
        show(loaded(hero, stats = MonthStats(episodes = 4, chapters = 9, finished = 1, movies = 3)))

        composeRule.onNode(hasText("9") and hasText(plural(R.plurals.stat_chapters, 9))).assertIsDisplayed()
    }

    private fun isHeading(text: String) =
        hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun sectionTitles_areHeadings() {
        show(loaded(hero, upNext = listOf(other)))

        composeRule.onNode(isHeading(str(R.string.home_title))).assertIsDisplayed()
        composeRule.onNode(isHeading(str(R.string.home_up_next))).assertIsDisplayed()
        composeRule.onNode(isHeading(str(R.string.home_this_month))).assertIsDisplayed()
    }

    @Test
    fun loadingState_showsNothing() {
        show(loaded(hero).copy(isLoading = true))

        composeRule.onNodeWithText(str(R.string.home_title)).assertDoesNotExist()
        composeRule.onNodeWithText("Ted Lasso").assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.home_empty_title)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(str(R.string.add_title)).assertDoesNotExist()
    }

    @Test
    fun fab_isShownOnAnEmptyTab() {
        show(loaded())

        composeRule.onNodeWithContentDescription(str(R.string.add_title)).assertIsDisplayed()
    }

    @Test
    fun emptyState_showsMessage() {
        show(loaded())

        composeRule.onNodeWithText(str(R.string.home_empty_title)).assertIsDisplayed()
    }

    @Test
    fun emptyTab_add_skipsSheetAndReportsThatKind() {
        val added = mutableListOf<Kind>()
        show(loaded(hero), onAdd = { added += it })

        composeRule.onNode(tab(Kind.MANGA)).performClick()
        composeRule.onNodeWithText(str(R.string.home_empty_title)).assertIsDisplayed()
        composeRule.onNode(hasText(str(R.string.add_title)) and hasClickAction()).performClick()

        assertEquals(listOf(Kind.MANGA), added)
        composeRule.onNodeWithText(str(R.string.kind_movie)).assertDoesNotExist() // the kind sheet stayed closed
    }

    @Test
    fun fab_addsTitle_whenAnItemIsBeingWatched() {
        val added = mutableListOf<Kind>()
        show(loaded(hero), onAdd = { added += it })

        composeRule.onNodeWithContentDescription(str(R.string.add_title)).performClick()
        composeRule.onNode(sheetOption(R.string.kind_manga)).performClick()
        assertEquals(listOf(Kind.MANGA), added)
    }

    private val mangaHero = WatchItem(
        title = "Berserk", progress = MangaProgress(volume = 2, chapter = 15), updatedAt = System.currentTimeMillis(),
    )

    private val threeTabs = HomeUiState(
        tabs = mapOf(
            Kind.MOVIE to HomeTab(hero = other),
            Kind.SERIES to HomeTab(hero = hero),
            Kind.MANGA to HomeTab(hero = mangaHero),
        ),
        initialKind = Kind.MOVIE,
        stats = MonthStats(episodes = 4, chapters = 9, finished = 1, movies = 3),
        isLoading = false,
    )

    @Test
    fun homeTabs_showEveryKindInOrder_initialKindSelected() {
        show(threeTabs.copy(initialKind = Kind.SERIES))

        Kind.entries.forEach { composeRule.onNode(tab(it)).assertIsDisplayed() }
        composeRule.onNode(tab(Kind.SERIES)).assertIsSelected()
        composeRule.onNodeWithText("Ted Lasso").assertIsDisplayed()
    }

    @Test
    fun homeTabs_swipeLeft_showsNextKind() {
        show(threeTabs)
        composeRule.onNodeWithText("Dune: Part Two").assertIsDisplayed()

        composeRule.onNodeWithTag(HOME_PAGER_TAG).performTouchInput { swipeLeft() }

        composeRule.onNodeWithText("Ted Lasso").assertIsDisplayed()
        composeRule.onNode(tab(Kind.SERIES)).assertIsSelected()
    }

    @Test
    fun homeTabs_tapManga_showsMangaHero() {
        show(threeTabs)

        composeRule.onNode(tab(Kind.MANGA)).performClick()

        composeRule.onNodeWithText("Berserk").assertIsDisplayed()
        composeRule.onNode(tab(Kind.MANGA)).assertIsSelected()
    }

    @Test
    fun fab_pickKind_selectsThatKindsTab() {
        show(threeTabs)
        composeRule.onNode(tab(Kind.MOVIE)).assertIsSelected()

        composeRule.onNodeWithContentDescription(str(R.string.add_title)).performClick()
        composeRule.onNode(sheetOption(R.string.kind_series)).performClick()

        composeRule.onNode(tab(Kind.SERIES)).assertIsSelected()
    }

    @Test
    fun homeTabs_laterInitialKindChange_doesNotMoveTheUser() {
        var state by mutableStateOf(threeTabs)
        composeRule.setContent {
            LidaTheme { HomeContent(state = state, onIncrement = {}, onOpen = {}, onAdd = {}) }
        }

        state = threeTabs.copy(initialKind = Kind.MANGA)

        composeRule.onNode(tab(Kind.MOVIE)).assertIsSelected()
        composeRule.onNodeWithText("Dune: Part Two").assertIsDisplayed()
    }

    @Test
    fun homeTabs_selectionSurvivesRecreation() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            LidaTheme { HomeContent(state = threeTabs, onIncrement = {}, onOpen = {}, onAdd = {}) }
        }
        composeRule.onNode(tab(Kind.MANGA)).performClick()
        composeRule.onNode(tab(Kind.MANGA)).assertIsSelected()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNode(tab(Kind.MANGA)).assertIsSelected()
        composeRule.onNodeWithText("Berserk").assertIsDisplayed()
    }

    @Test
    fun stats_visibleOnEveryTab() {
        show(threeTabs)

        Kind.entries.forEach { kind ->
            composeRule.onNode(tab(kind)).performClick()
            composeRule.onAllNodes(hasText("9") and hasText(plural(R.plurals.stat_chapters, 9)))
                .filterToOne(onVisiblePage)
                .performScrollTo()
                .assertIsDisplayed()
        }
    }
}
