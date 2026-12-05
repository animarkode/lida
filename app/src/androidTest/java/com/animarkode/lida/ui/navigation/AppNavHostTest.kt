package com.animarkode.lida.ui.navigation

import androidx.activity.BackEventCompat
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasNoClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.animarkode.lida.LidaApp
import com.animarkode.lida.MainActivity
import com.animarkode.lida.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppNavHostTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun cleanBefore() = clearLibrary()

    @After
    fun cleanAfter() = clearLibrary()

    /**
     * Soft-deletes every item in the REAL debug database (the app's own repository, not an in-memory one),
     * so tests don't depend on each other. Running this suite therefore hides any titles on the device.
     */
    private fun clearLibrary() = runBlocking {
        val repo = (composeRule.activity.application as LidaApp).container.watchRepository
        repo.observeItems().first().forEach { repo.delete(it.id) }
    }

    private fun str(id: Int) = composeRule.activity.getString(id)

    private fun navItem(labelRes: Int): SemanticsNodeInteraction =
        composeRule.onNode(hasText(str(labelRes)) and hasClickAction())

    private fun homeTitle() = composeRule.onNodeWithText(str(R.string.home_title))

    /** The Library top-bar title; the bottom-bar item with the same text is clickable, the title is not. */
    private fun libraryTitleMatcher() = hasText(str(R.string.library_title)) and hasNoClickAction()

    private fun assertOnHome() = homeTitle().assertIsDisplayed()

    private fun assertOnLibrary() = composeRule.onNode(libraryTitleMatcher()).assertIsDisplayed()

    private fun waitForHome() = composeRule.waitUntil(5_000) {
        composeRule.onAllNodesWithText(str(R.string.home_title)).fetchSemanticsNodes().isNotEmpty()
    }

    /** From the empty Home: adds a title through the Edit screen and waits until Home shows again. */
    private fun addTitle(title: String) {
        startAdd(R.string.kind_series)
        composeRule.onNodeWithText(str(R.string.field_title)).performTextInput(title)
        composeRule.onNodeWithText(str(R.string.field_platform)).performScrollTo().performTextInput("Max")
        composeRule.onNodeWithText(str(R.string.save)).performClick()
        waitForHome()
        // Home keeps the tab it was on (Movies on an empty library), so switch to Series to see the title.
        composeRule.onNode(hasText(str(R.string.tab_series)) and hasClickAction()).performClick()
        composeRule.onNodeWithText(title).assertIsDisplayed()
    }

    /** Taps the Add FAB and picks the kind with the given label in the chooser sheet. */
    private fun startAdd(kindLabelRes: Int) {
        composeRule.onNodeWithContentDescription(str(R.string.add_title)).performClick()
        // The Home tabs may carry the same text as a sheet option, so tabs are excluded.
        composeRule.onNode(
            hasText(str(kindLabelRes)) and hasClickAction() and !SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
        ).performClick()
    }

    private fun openDetailsFromHome() {
        composeRule.onNodeWithText(str(R.string.home_details)).performClick()
        composeRule.onNodeWithText(str(R.string.details_where_stopped)).assertIsDisplayed()
    }

    @Test
    fun startsOnHome_withBothTabs() {
        assertOnHome()
        navItem(R.string.nav_home).assertIsSelected()
        navItem(R.string.nav_library).assertIsDisplayed()
    }

    @Test
    fun bottomNav_switchesToLibraryAndBack_reselectIsHarmless() {
        navItem(R.string.nav_library).performClick()
        assertOnLibrary()
        navItem(R.string.nav_library).assertIsSelected()

        navItem(R.string.nav_library).performClick() // reselect: nothing happens
        assertOnLibrary()

        navItem(R.string.nav_home).performClick()
        assertOnHome()
        navItem(R.string.nav_home).assertIsSelected()
    }

    @Test
    fun addFab_pickManga_opensMangaForm() {
        startAdd(R.string.kind_manga)

        composeRule.onNodeWithText(str(R.string.edit_title_new)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(str(R.string.volume_increase)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun bottomBar_isHiddenOnEditScreen() {
        startAdd(R.string.kind_series)
        composeRule.onNodeWithText(str(R.string.edit_title_new)).assertIsDisplayed()

        composeRule.waitUntil(5_000) { composeRule.onAllNodes(hasText(str(R.string.nav_home)) and hasClickAction()).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun doubleTapBack_onEditScreen_returnsToHome() {
        startAdd(R.string.kind_series)
        composeRule.onNodeWithText(str(R.string.edit_title_new)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.back)).performTouchInput {
            click()
            click()
        }

        assertOnHome()
    }

    @Test
    fun homeToDetailsToEditAndBack_returnsThroughDetailsToHome() {
        addTitle("Flow ${System.nanoTime()}")
        openDetailsFromHome()

        composeRule.onNodeWithContentDescription(str(R.string.edit_entry)).performClick()
        composeRule.onNodeWithText(str(R.string.edit_title_existing)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.back)).performClick()
        composeRule.onNodeWithText(str(R.string.details_where_stopped)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.back)).performClick()
        assertOnHome()
    }

    @Test
    fun doubleTapBack_onDetailsOpenedFromHome_returnsToHomeOnly() {
        addTitle("Double ${System.nanoTime()}")
        openDetailsFromHome()

        composeRule.onNodeWithContentDescription(str(R.string.back)).performTouchInput {
            click()
            click()
        }

        assertOnHome()
    }

    @Test
    fun doubleTapBack_onDetailsOpenedFromLibrary_returnsToLibraryOnly() {
        val title = "Shelf ${System.nanoTime()}"
        addTitle(title)
        navItem(R.string.nav_library).performClick()
        assertOnLibrary()
        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText(str(R.string.details_where_stopped)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.back)).performTouchInput {
            click()
            click()
        }

        assertOnLibrary()
        navItem(R.string.nav_library).assertIsSelected()
    }

    @Test
    fun deleteFromEdit_returnsThroughDetailsToHome() {
        val title = "Gone ${System.nanoTime()}"
        addTitle(title)
        openDetailsFromHome()
        composeRule.onNodeWithContentDescription(str(R.string.edit_entry)).performClick()
        composeRule.onNodeWithText(str(R.string.delete_entry)).performScrollTo().performClick()

        waitForHome()
        composeRule.onNodeWithText(title).assertDoesNotExist()
    }

    @Test
    fun tabState_isSavedAndRestoredAcrossTabSwitches() {
        addTitle("Tabs ${System.nanoTime()}")
        navItem(R.string.nav_library).performClick()
        assertOnLibrary()
        val plannedChip = hasText(str(R.string.filter_planned)) and hasClickAction()
        composeRule.onNode(plannedChip).performClick()
        composeRule.onNode(plannedChip).assertIsSelected()

        navItem(R.string.nav_home).performClick()
        assertOnHome()
        navItem(R.string.nav_library).performClick()
        assertOnLibrary()

        composeRule.onNode(plannedChip).assertIsSelected()
    }

    @Test
    fun libraryFab_sitsAboveTheBottomBar() {
        addTitle("Fab ${System.nanoTime()}")
        navItem(R.string.nav_library).performClick()
        assertOnLibrary()

        val fab = composeRule.onNode(hasText(str(R.string.add_title)) and hasClickAction())
        fab.assertIsDisplayed()
        val fabBottom = fab.getUnclippedBoundsInRoot().bottom
        val barTop = composeRule.onNodeWithTag(BOTTOM_BAR_TAG).getUnclippedBoundsInRoot().top
        assertTrue("FAB bottom $fabBottom must not pass bar top $barTop", fabBottom <= barTop)
    }

    /**
     * Starts a predictive back gesture, seeks it to [progress], advances frames (bounded) until [ready], runs
     * [atProgress], and always commits the gesture and restores the clock afterwards.
     */
    private fun withPredictiveBack(progress: Float, ready: () -> Boolean, atProgress: () -> Unit) {
        val dispatcher = composeRule.activity.onBackPressedDispatcher
        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.runOnUiThread { dispatcher.dispatchOnBackStarted(BackEventCompat(0f, 0f, 0f, BackEventCompat.EDGE_LEFT)) }
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.runOnUiThread { dispatcher.dispatchOnBackProgressed(BackEventCompat(0f, 0f, progress, BackEventCompat.EDGE_LEFT)) }
            repeat(30) { if (!ready()) composeRule.mainClock.advanceTimeByFrame() }
            atProgress()
        } finally {
            composeRule.runOnUiThread { dispatcher.onBackPressed() }
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun predictiveBack_fromDetails_usesTheSameSlideAsInAppBack() {
        addTitle("Gesture ${System.nanoTime()}")
        composeRule.waitForIdle()
        val home = homeTitle()
        val homeRestX = home.fetchSemanticsNode().positionInRoot.x
        openDetailsFromHome()
        composeRule.waitForIdle()
        val marker = composeRule.onNodeWithText(str(R.string.details_where_stopped))
        val restX = marker.fetchSemanticsNode().positionInRoot.x
        val restWidth = marker.fetchSemanticsNode().boundsInRoot.width
        val width = composeRule.onRoot().fetchSemanticsNode().size.width

        withPredictiveBack(
            progress = 0.5f,
            ready = { marker.fetchSemanticsNode().positionInRoot.x - restX > 0f },
        ) {
            // Our popExit slides right by up to width / 4 without scaling; the library's default predictive pop scales the screen down.
            val shift = marker.fetchSemanticsNode().positionInRoot.x - restX
            val midWidth = marker.fetchSemanticsNode().boundsInRoot.width
            assertTrue("Details should slide right mid-gesture (shift $shift, width $width)", shift > width / 16f)
            assertEquals("Details must not be scaled mid-gesture", restWidth, midWidth, 1f)

            // Our popEnter slides Home in from the left (starting at -width / 4); the default does not translate it.
            val homeShift = home.fetchSemanticsNode().positionInRoot.x - homeRestX
            assertTrue("Home should still be left of its resting place (shift $homeShift)", homeShift < -width / 64f)
        }

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(str(R.string.details_where_stopped)).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText(str(R.string.details_where_stopped)).assertDoesNotExist()
        assertOnHome()
    }
}
