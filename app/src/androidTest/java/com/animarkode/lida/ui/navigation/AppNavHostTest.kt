package com.animarkode.lida.ui.navigation

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.animarkode.lida.LidaApp
import com.animarkode.lida.MainActivity
import com.animarkode.lida.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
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

    private fun str(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    /** A destination of the floating bar: icon-only, named by its content description. */
    private fun navItem(labelRes: Int): SemanticsNodeInteraction =
        composeRule.onNode(hasContentDescription(str(labelRes)) and hasClickAction())

    /** An item of the add menu, named by its content description. */
    private fun menuItem(labelRes: Int): SemanticsNodeInteraction =
        composeRule.onNode(hasContentDescription(str(labelRes)) and hasClickAction())

    private fun addButton() = composeRule.onNodeWithTag(ADD_BUTTON_TAG)

    private fun waitForText(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForNoText(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
    }

    /** From Home on an empty library (Movies shown): adds a movie through the sheet and waits for its hero. */
    private fun addMovie(title: String) {
        addButton().performClick()
        composeRule.onNodeWithText(str(R.string.sheet_new_movie)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.field_title)).performTextInput(title)
        composeRule.onNode(hasText(str(R.string.add)) and hasClickAction()).performClick()
        waitForNoText(str(R.string.sheet_new_movie))
        composeRule.onNodeWithContentDescription(str(R.string.update_progress_for, title)).assertIsDisplayed()
    }

    @Test
    fun startsOnHome_withThreeDestinations() {
        navItem(R.string.nav_home).assertIsSelected()
        navItem(R.string.nav_library).assertIsDisplayed()
        navItem(R.string.nav_stats).assertIsDisplayed()
    }

    @Test
    fun bar_switchesToLibraryAndStatsAndBack() {
        navItem(R.string.nav_library).performClick()
        composeRule.onNodeWithText(str(R.string.library_title)).assertIsDisplayed()
        navItem(R.string.nav_library).assertIsSelected()

        navItem(R.string.nav_stats).performClick()
        composeRule.onNodeWithText(str(R.string.stats_title)).assertIsDisplayed()
        navItem(R.string.nav_stats).assertIsSelected()

        navItem(R.string.nav_home).performClick()
        navItem(R.string.nav_home).assertIsSelected()
    }

    @Test
    fun addOnHome_opensSheetForTheKindShown() {
        composeRule.onNodeWithContentDescription(str(R.string.add_movie)).performClick()

        composeRule.onNodeWithText(str(R.string.sheet_new_movie)).assertIsDisplayed()
    }

    @Test
    fun addElsewhere_opensMenu_pickMangaOpensMangaSheet() {
        navItem(R.string.nav_library).performClick()
        composeRule.onNodeWithContentDescription(str(R.string.add)).performClick()

        menuItem(R.string.kind_manga).performClick()

        composeRule.onNodeWithText(str(R.string.sheet_new_manga)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(str(R.string.volume_increase)).assertIsDisplayed()
    }

    @Test
    fun addMenu_closesWithItsButton() {
        navItem(R.string.nav_stats).performClick()
        composeRule.onNodeWithContentDescription(str(R.string.add)).performClick()
        menuItem(R.string.kind_series).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.add_menu_close)).performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasContentDescription(str(R.string.kind_series))).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun addTitle_showsSnackbar_andUndoRemovesIt() {
        val title = "Added ${System.nanoTime()}"
        addMovie(title)
        composeRule.onNodeWithText(str(R.string.snack_added, title)).assertIsDisplayed()

        composeRule.onNodeWithText(str(R.string.undo)).performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasContentDescription(str(R.string.update_progress_for, title))).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText(str(R.string.home_empty_title)).assertIsDisplayed()
    }

    @Test
    fun deleteFromSheet_thenUndo_bringsTheTitleBack() {
        val title = "Gone ${System.nanoTime()}"
        addMovie(title)
        composeRule.onNodeWithContentDescription(str(R.string.update_progress_for, title)).performClick()

        composeRule.onNodeWithContentDescription(str(R.string.delete_entry)).performClick()
        waitForText(str(R.string.snack_deleted, title))
        composeRule.onNodeWithText(str(R.string.home_empty_title)).assertIsDisplayed()

        composeRule.onNodeWithText(str(R.string.undo)).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasContentDescription(str(R.string.update_progress_for, title))).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun libraryFilter_isRestoredAcrossTabSwitches() {
        addMovie("Tabs ${System.nanoTime()}")
        navItem(R.string.nav_library).performClick()
        val plannedChip = hasText(str(R.string.filter_planned)) and hasClickAction()
        composeRule.onNode(plannedChip).performClick()
        composeRule.onNode(plannedChip).assertIsSelected()

        navItem(R.string.nav_home).performClick()
        navItem(R.string.nav_library).performClick()

        composeRule.onNode(plannedChip).assertIsSelected()
    }

    @Test
    fun addButton_sitsBesideTheBar() {
        val fab = addButton().getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithTag(BOTTOM_BAR_TAG).getUnclippedBoundsInRoot()
        assertTrue("FAB ($fab) must sit right of the bar ($bar)", fab.left >= bar.right)
    }
}
