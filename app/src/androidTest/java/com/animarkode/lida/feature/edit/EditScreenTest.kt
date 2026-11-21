package com.animarkode.lida.feature.edit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.Kind
import com.animarkode.lida.data.model.Status
import com.animarkode.lida.ui.theme.LidaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun str(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun show(
        state: EditUiState = EditUiState(title = "Ted Lasso", season = 3, episode = 7),
        onStatusChange: (Status) -> Unit = {},
        onSeasonDecrement: () -> Unit = {},
        onSeasonIncrement: () -> Unit = {},
        onEpisodeDecrement: () -> Unit = {},
        onEpisodeIncrement: () -> Unit = {},
        onTimeShift: (Int) -> Unit = {},
        onTimeClear: () -> Unit = {},
    ) = composeRule.setContent {
        LidaTheme {
            EditContent(
                state = state,
                onTitleChange = {},
                onKindChange = {},
                onStatusChange = onStatusChange,
                onSeasonDecrement = onSeasonDecrement,
                onSeasonIncrement = onSeasonIncrement,
                onEpisodeDecrement = onEpisodeDecrement,
                onEpisodeIncrement = onEpisodeIncrement,
                onTimeShift = onTimeShift,
                onTimeFieldChange = { _, _ -> },
                onTimeClear = onTimeClear,
                onSave = {},
                onDelete = {},
                onBack = {},
            )
        }
    }

    private fun clickDescribed(id: Int) =
        composeRule.onNodeWithContentDescription(str(id)).performScrollTo().performClick()

    private fun clickText(id: Int) = composeRule.onNodeWithText(str(id)).performScrollTo().performClick()

    @Test
    fun steppers_callBack() {
        var seasonDec = 0
        var seasonInc = 0
        var episodeDec = 0
        var episodeInc = 0
        show(
            onSeasonDecrement = { seasonDec++ },
            onSeasonIncrement = { seasonInc++ },
            onEpisodeDecrement = { episodeDec++ },
            onEpisodeIncrement = { episodeInc++ },
        )

        clickDescribed(R.string.season_decrease)
        clickDescribed(R.string.season_increase)
        clickDescribed(R.string.season_increase)
        clickDescribed(R.string.episode_decrease)
        clickDescribed(R.string.episode_increase)

        assertEquals(1, seasonDec)
        assertEquals(2, seasonInc)
        assertEquals(1, episodeDec)
        assertEquals(1, episodeInc)
    }

    @Test
    fun steppers_showValuesOrDashWhenUnset() {
        show(EditUiState(title = "x", season = 3, episode = null))

        composeRule.onNodeWithText("3").assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.value_none)).assertIsDisplayed()
    }

    @Test
    fun shiftChips_callBackWithDeltas() {
        val deltas = mutableListOf<Int>()
        show(onTimeShift = { deltas += it })

        clickText(R.string.time_shift_minus_30s)
        clickText(R.string.time_shift_plus_30s)
        clickText(R.string.time_shift_plus_1m)
        clickText(R.string.time_shift_plus_5m)

        assertEquals(listOf(-30, 30, 60, 300), deltas)
    }

    @Test
    fun clear_callsBack() {
        var cleared = 0
        show(onTimeClear = { cleared++ })

        clickText(R.string.time_clear)

        assertEquals(1, cleared)
    }

    @Test
    fun statusSegment_callsBackAndReflectsSelection() {
        var picked: Status? = null
        show(onStatusChange = { picked = it })

        composeRule.onNodeWithText(str(R.string.status_watching)).assertIsSelected()
        clickText(R.string.status_planned)

        assertEquals(Status.PLANNED, picked)
    }

    @Test
    fun steppers_hiddenForMovie() {
        show(EditUiState(title = "Dune", kind = Kind.MOVIE))

        composeRule.onNodeWithContentDescription(str(R.string.season_increase)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(str(R.string.episode_increase)).assertDoesNotExist()
    }

    @Test
    fun timeBoxes_showSplitTimecode() {
        show(EditUiState(title = "x", timestampSeconds = 4360))

        composeRule.onNodeWithContentDescription(str(R.string.time_hours)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(str(R.string.time_minutes)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(str(R.string.time_seconds)).assertIsDisplayed()
    }
}
