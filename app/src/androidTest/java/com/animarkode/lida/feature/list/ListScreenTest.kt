package com.animarkode.lida.feature.list

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.Status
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
        onOpen: (String) -> Unit = {},
        onFilterChange: (Status) -> Unit = {},
    ) = composeRule.setContent {
        LidaTheme {
            ListContent(state = state, onFilterChange = onFilterChange, onOpen = onOpen, bottomPadding = 0.dp)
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
    fun emptyLibrary_showsHint_andNoFilters() {
        show(stateOf())

        composeRule.onNodeWithText(str(R.string.empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.empty_hint)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.filter_in_progress)).assertDoesNotExist()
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

        composeRule.onNode(hasText(str(R.string.filter_in_progress)) and hasText("1")).assertIsSelected()
        composeRule.onNode(hasText(str(R.string.filter_planned)) and hasText("2")).assertIsDisplayed()
        composeRule.onNode(hasText(str(R.string.filter_finished)) and hasText("0")).assertIsDisplayed()

        composeRule.onNodeWithText(str(R.string.filter_planned)).performClick()
        assertEquals(Status.PLANNED, picked)
    }

    @Test
    fun row_showsProgressSegments_andOpensOnTap() {
        val item = WatchItem(title = "Severance", progress = SeriesProgress(season = 2, episode = 5), updatedAt = 1)
        var opened: String? = null
        show(stateOf(item), onOpen = { opened = it })

        composeRule.onNode(hasText("Severance") and hasText("2") and hasText("5")).assertIsDisplayed()
        composeRule.onNodeWithText("Severance").performClick()
        assertEquals(item.id, opened)
    }

    @Test
    fun movieRow_showsTimestamp() {
        val item = WatchItem(title = "Dune", progress = MovieProgress(timestamp = "1:23:45"), updatedAt = 1)
        show(stateOf(item))

        composeRule.onNode(hasText("Dune") and hasText("1:23:45")).assertIsDisplayed()
    }

    @Test
    fun unstartedMovie_saysNotStarted() {
        val item = WatchItem(title = "Dune", progress = MovieProgress(), updatedAt = 1)
        show(stateOf(item))

        composeRule.onNode(hasText("Dune") and hasText(str(R.string.not_started))).assertIsDisplayed()
    }
}
