package com.animarkode.lida.ui.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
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

    /** Soft-deletes every item through the app's repository so tests don't depend on each other. */
    private fun clearLibrary() = runBlocking {
        val repo = (composeRule.activity.application as LidaApp).container.watchRepository
        repo.observeItems().first().forEach { repo.delete(it.id) }
    }

    private fun str(id: Int) = composeRule.activity.getString(id)

    @Test
    fun doubleTapBack_onEditScreen_returnsToList() {
        composeRule.onNodeWithText(str(R.string.add_title)).performClick()
        composeRule.onNodeWithText(str(R.string.edit_title_new)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.back)).performTouchInput {
            click()
            click()
        }

        composeRule.onNodeWithText(str(R.string.library_title)).assertIsDisplayed()
    }

    private fun addTitle(title: String) {
        composeRule.onNodeWithText(str(R.string.add_title)).performClick()
        composeRule.onNodeWithText(str(R.string.field_title)).performTextInput(title)
        composeRule.onNodeWithText(str(R.string.field_platform)).performScrollTo().performTextInput("Max")
        composeRule.onNodeWithText(str(R.string.save)).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(str(R.string.library_title)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun cardToDetailsToEditAndBack_returnsThroughDetailsToList() {
        val title = "Flow ${System.nanoTime()}"
        addTitle(title)

        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText(str(R.string.details_where_stopped)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.edit_entry)).performClick()
        composeRule.onNodeWithText(str(R.string.edit_title_existing)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.back)).performClick()
        composeRule.onNodeWithText(str(R.string.details_where_stopped)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.back)).performClick()
        composeRule.onNodeWithText(str(R.string.library_title)).assertIsDisplayed()
    }

    @Test
    fun doubleTapBack_onDetailsScreen_returnsToListOnly() {
        val title = "Double ${System.nanoTime()}"
        addTitle(title)
        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText(str(R.string.details_where_stopped)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.back)).performTouchInput {
            click()
            click()
        }

        composeRule.onNodeWithText(str(R.string.library_title)).assertIsDisplayed()
    }

    @Test
    fun deleteFromEdit_returnsThroughDetailsToList() {
        val title = "Gone ${System.nanoTime()}"
        addTitle(title)

        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithContentDescription(str(R.string.edit_entry)).performClick()
        composeRule.onNodeWithText(str(R.string.delete_entry)).performScrollTo().performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(str(R.string.library_title)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(title).assertDoesNotExist()
    }
}
