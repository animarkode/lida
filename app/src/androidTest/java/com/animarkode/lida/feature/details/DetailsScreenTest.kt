package com.animarkode.lida.feature.details

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.ui.theme.LidaTheme
import java.text.DateFormat
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DetailsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun str(id: Int, vararg args: Any) = context.getString(id, *args)

    private val ted = WatchItem(
        id = "ted-id", title = "Ted Lasso", status = Status.WATCHING,
        progress = SeriesProgress(season = 3, episode = 7, timestamp = "24:10"), updatedAt = 1_700_000_000_000L,
        platform = "Apple TV+", rating = 4, notes = "Skip the recap.",
    )

    private fun show(
        state: DetailsUiState = DetailsUiState.Content(ted),
        onBack: () -> Unit = {},
        onEdit: (String) -> Unit = {},
    ) = composeRule.setContent {
        LidaTheme { DetailsContent(state, onBack = onBack, onEdit = onEdit) }
    }

    @Test
    fun rendersTheItemFields() {
        show()

        composeRule.onNodeWithText("Ted Lasso").assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.status_watching)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.kind_series)).assertIsDisplayed()
        composeRule.onNodeWithText("Apple TV+").assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.details_where_stopped)).assertIsDisplayed()
        composeRule.onNodeWithText("3").assertIsDisplayed()
        composeRule.onNodeWithText("7").assertIsDisplayed()
        composeRule.onNodeWithText("24:10").assertIsDisplayed()
        val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ted.updatedAt))
        composeRule.onNodeWithText(str(R.string.details_last_watched, date)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.field_notes)).assertIsDisplayed()
        composeRule.onNodeWithText("Skip the recap.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(str(R.string.rated_stars, 4)).assertIsDisplayed()
    }

    @Test
    fun missingValues_showDash() {
        show(DetailsUiState.Content(ted.copy(progress = SeriesProgress(), platform = null)))

        composeRule.onAllNodesWithText(str(R.string.value_none)).assertCountEquals(3)
        composeRule.onNodeWithText("Apple TV+").assertDoesNotExist()
    }

    @Test
    fun editButton_callsBackWithTheId() {
        var edited: String? = null
        show(onEdit = { edited = it })

        composeRule.onNodeWithContentDescription(str(R.string.edit_entry)).performClick()

        assertEquals("ted-id", edited)
    }

    @Test
    fun backIcon_callsBack() {
        var backs = 0
        show(onBack = { backs++ })

        composeRule.onNodeWithContentDescription(str(R.string.back)).performClick()

        assertEquals(1, backs)
    }

    @Test
    fun unrated_hidesTheRatingSection() {
        show(DetailsUiState.Content(ted.copy(rating = null)))

        composeRule.onNodeWithContentDescription(str(R.string.rated_stars, 4)).assertDoesNotExist()
    }

    @Test
    fun blankNotes_hidesTheNotesSection() {
        show(DetailsUiState.Content(ted.copy(notes = "  ")))

        composeRule.onNodeWithText(str(R.string.field_notes)).assertDoesNotExist()
    }

    @Test
    fun missing_callsBackOnce() {
        var backs = 0
        show(DetailsUiState.Missing, onBack = { backs++ })

        composeRule.waitForIdle()

        assertEquals(1, backs)
    }

    @Test
    fun loading_doesNotCallBack() {
        var backs = 0
        show(DetailsUiState.Loading, onBack = { backs++ })

        composeRule.waitForIdle()

        assertEquals(0, backs)
    }

    @Test
    fun movie_hidesSeasonAndEpisode_keepsTimecode() {
        show(DetailsUiState.Content(ted.copy(progress = MovieProgress(timestamp = "24:10"))))

        composeRule.onNodeWithText(str(R.string.field_season)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.field_episode)).assertDoesNotExist()
        composeRule.onNodeWithText("24:10").assertIsDisplayed()
    }

    @Test
    fun series_showsSeasonAndEpisodeLabels() {
        show()

        composeRule.onNodeWithText(str(R.string.field_season)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.field_episode)).assertIsDisplayed()
    }
}
