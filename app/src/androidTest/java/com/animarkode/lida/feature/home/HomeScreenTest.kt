package com.animarkode.lida.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.Kind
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

    private fun show(
        state: HomeUiState,
        onOpen: (String) -> Unit = {},
        onKindShown: (Kind) -> Unit = {},
    ) = composeRule.setContent {
        LidaTheme { HomeContent(state = state, onOpen = onOpen, onKindShown = onKindShown, bottomPadding = 0.dp) }
    }

    /** A loaded state whose [kind] tab holds [hero] and [upNext]; that tab opens first. */
    private fun loaded(
        hero: WatchItem? = null,
        upNext: List<WatchItem> = emptyList(),
        kind: Kind = hero?.kind ?: Kind.MOVIE,
    ) = HomeUiState(
        tabs = Kind.entries.associateWith { HomeTab() } + (kind to HomeTab(hero, upNext)),
        initialKind = kind,
        isLoading = false,
    )

    /** A kind chip; the hero card may carry the same text (manga has no platform), so only chips match. */
    private fun tab(kind: Kind) =
        hasText(str(kind.ui().tabLabel)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

    private fun isHeading(text: String) =
        hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private val hero = WatchItem(
        title = "Ted Lasso", progress = SeriesProgress(season = 3, episode = 7, timestamp = "24:10"),
        platform = "Apple TV+", updatedAt = System.currentTimeMillis(),
    )
    private val other = WatchItem(
        title = "Severance", progress = SeriesProgress(season = 2, episode = 5), updatedAt = System.currentTimeMillis(),
    )
    private val movie = WatchItem(
        title = "Dune: Part Two", progress = MovieProgress(timestamp = "1:12:40"), platform = "Max",
        updatedAt = System.currentTimeMillis(),
    )
    private val manga = WatchItem(
        title = "Berserk", progress = MangaProgress(volume = 2, chapter = 15), updatedAt = System.currentTimeMillis(),
    )

    @Test
    fun hero_showsTitlePlatformAndTiles_andOpensOnTap() {
        var opened: String? = null
        show(loaded(hero), onOpen = { opened = it })

        composeRule.onNode(
            hasText("Ted Lasso") and hasText("Apple TV+") and hasText(str(R.string.field_season)) and
                hasText("3") and hasText("7") and hasText("24:10"),
        ).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.update_progress_for, "Ted Lasso")).performClick()
        assertEquals(hero.id, opened)
    }

    @Test
    fun hero_withoutPlatform_showsKindName() {
        show(loaded(other))

        composeRule.onNode(hasText("Severance") and hasText(str(R.string.kind_series))).assertIsDisplayed()
    }

    @Test
    fun alsoWatching_isHeading_andRowOpensItem() {
        var opened: String? = null
        show(loaded(hero, upNext = listOf(other)), onOpen = { opened = it })

        composeRule.onNode(isHeading(str(R.string.home_also_watching))).assertIsDisplayed()
        composeRule.onNodeWithText("Severance").performClick()
        assertEquals(other.id, opened)
    }

    @Test
    fun title_followsTheKindShown() {
        show(loaded(manga))

        composeRule.onNode(isHeading(str(R.string.home_continue_reading))).assertIsDisplayed()
    }

    @Test
    fun loadingState_showsNothing() {
        show(loaded(hero).copy(isLoading = true))

        composeRule.onNodeWithText("Ted Lasso").assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.home_empty_title)).assertDoesNotExist()
    }

    @Test
    fun emptyTab_showsMessage() {
        show(loaded())

        composeRule.onNodeWithText(str(R.string.home_empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.home_empty_hint)).assertIsDisplayed()
    }

    private val threeTabs = HomeUiState(
        tabs = mapOf(
            Kind.MOVIE to HomeTab(hero = movie),
            Kind.SERIES to HomeTab(hero = hero),
            Kind.MANGA to HomeTab(hero = manga),
        ),
        initialKind = Kind.MOVIE,
        isLoading = false,
    )

    @Test
    fun kindChips_showEveryKind_initialKindSelected_andReported() {
        val shown = mutableListOf<Kind>()
        show(threeTabs.copy(initialKind = Kind.SERIES), onKindShown = { shown += it })

        Kind.entries.forEach { composeRule.onNode(tab(it)).assertIsDisplayed() }
        composeRule.onNode(tab(Kind.SERIES)).assertIsSelected()
        composeRule.onNodeWithText("Ted Lasso").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(Kind.SERIES, shown.last()) }
    }

    @Test
    fun swipeLeft_showsNextKind_andReportsIt() {
        val shown = mutableListOf<Kind>()
        show(threeTabs, onKindShown = { shown += it })
        composeRule.onNodeWithText("Dune: Part Two").assertIsDisplayed()

        composeRule.onNodeWithTag(HOME_PAGER_TAG).performTouchInput { swipeLeft() }

        composeRule.onNodeWithText("Ted Lasso").assertIsDisplayed()
        composeRule.onNode(tab(Kind.SERIES)).assertIsSelected()
        composeRule.runOnIdle { assertEquals(Kind.SERIES, shown.last()) }
    }

    @Test
    fun tapMangaChip_showsMangaHero() {
        show(threeTabs)

        composeRule.onNode(tab(Kind.MANGA)).performClick()

        composeRule.onNodeWithText("Berserk").assertIsDisplayed()
        composeRule.onNode(tab(Kind.MANGA)).assertIsSelected()
    }

    @Test
    fun laterInitialKindChange_doesNotMoveTheUser() {
        var state by mutableStateOf(threeTabs)
        composeRule.setContent {
            LidaTheme { HomeContent(state = state, onOpen = {}, onKindShown = {}, bottomPadding = 0.dp) }
        }

        state = threeTabs.copy(initialKind = Kind.MANGA)

        composeRule.onNode(tab(Kind.MOVIE)).assertIsSelected()
        composeRule.onNodeWithText("Dune: Part Two").assertIsDisplayed()
    }

    @Test
    fun selectionSurvivesRecreation() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            LidaTheme { HomeContent(state = threeTabs, onOpen = {}, onKindShown = {}, bottomPadding = 0.dp) }
        }
        composeRule.onNode(tab(Kind.MANGA)).performClick()
        composeRule.onNode(tab(Kind.MANGA)).assertIsSelected()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNode(tab(Kind.MANGA)).assertIsSelected()
        composeRule.onNodeWithText("Berserk").assertIsDisplayed()
    }
}
