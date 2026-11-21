package com.animarkode.lida.feature.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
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
        onTimeFieldChange: (TimecodeField, String) -> Unit = { _, _ -> },
        onTimeClear: () -> Unit = {},
        onSave: () -> Unit = {},
        onDelete: () -> Unit = {},
        onBack: () -> Unit = {},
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
                onTimeFieldChange = onTimeFieldChange,
                onTimeClear = onTimeClear,
                onSave = onSave,
                onDelete = onDelete,
                onBack = onBack,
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

    private fun box(id: Int) = composeRule.onNodeWithContentDescription(str(id))

    @Test
    fun timeBoxes_showSplitTimecode() {
        show(EditUiState(title = "x", timestampSeconds = 4360))

        box(R.string.time_hours).assertTextEquals("1")
        box(R.string.time_minutes).assertTextEquals("12")
        box(R.string.time_seconds).assertTextEquals("40")
    }

    @Test
    fun timeBoxes_zeroIsPadded_unsetIsEmpty() {
        show(EditUiState(title = "x", timestampSeconds = 0))
        box(R.string.time_hours).assertTextEquals("0")
        box(R.string.time_minutes).assertTextEquals("00")
        box(R.string.time_seconds).assertTextEquals("00")
    }

    @Test
    fun timeBoxes_unsetIsEmpty() {
        show(EditUiState(title = "x", timestampSeconds = null))
        box(R.string.time_hours).assertTextEquals("")
        box(R.string.time_minutes).assertTextEquals("")
        box(R.string.time_seconds).assertTextEquals("")
    }

    @Test
    fun timeBox_typingIntoFocusedBox_commitsTypedNumber() {
        val changes = mutableListOf<Pair<TimecodeField, String>>()
        show(EditUiState(title = "x", timestampSeconds = 0), onTimeFieldChange = { f, t -> changes += f to t })

        box(R.string.time_hours).performTextReplacement("5")

        assertEquals(TimecodeField.HOURS to "5", changes.last())
    }

    @Test
    fun timeBox_canBeClearedThenTyped() {
        val changes = mutableListOf<Pair<TimecodeField, String>>()
        show(EditUiState(title = "x", timestampSeconds = 0), onTimeFieldChange = { f, t -> changes += f to t })

        box(R.string.time_minutes).performTextClearance()
        box(R.string.time_minutes).assertTextEquals("")
        box(R.string.time_minutes).performTextInput("7")

        assertEquals(TimecodeField.MINUTES to "", changes.first())
        assertEquals(TimecodeField.MINUTES to "7", changes.last())
        box(R.string.time_minutes).assertTextEquals("7")
    }

    @Test
    fun timeBox_thirdDigitIsIgnored() {
        val changes = mutableListOf<Pair<TimecodeField, String>>()
        show(EditUiState(title = "x", timestampSeconds = 0), onTimeFieldChange = { f, t -> changes += f to t })

        box(R.string.time_seconds).performTextReplacement("12")
        box(R.string.time_seconds).performTextInput("3")

        assertEquals(TimecodeField.SECONDS to "12", changes.last())
        box(R.string.time_seconds).assertTextEquals("12")
    }

    @Test
    fun timeBox_nonDigitsAreIgnored() {
        val changes = mutableListOf<Pair<TimecodeField, String>>()
        show(EditUiState(title = "x", timestampSeconds = 0), onTimeFieldChange = { f, t -> changes += f to t })

        box(R.string.time_minutes).performTextReplacement("4")
        box(R.string.time_minutes).performTextInput("x")

        assertEquals(TimecodeField.MINUTES to "4", changes.last())
    }

    @Test
    fun saveButton_callsBack() {
        var saved = 0
        show(onSave = { saved++ })
        clickText(R.string.save)
        assertEquals(1, saved)
    }

    @Test
    fun backButton_callsBack() {
        var backed = 0
        show(onBack = { backed++ })
        composeRule.onNodeWithContentDescription(str(R.string.back)).performClick()
        assertEquals(1, backed)
    }

    @Test
    fun deleteButton_shownOnlyForExistingItem_andCallsBack() {
        var deleted = 0
        show(EditUiState(isNew = false, title = "x"), onDelete = { deleted++ })
        clickText(R.string.delete)
        assertEquals(1, deleted)
    }

    @Test
    fun deleteButton_hiddenForNewItem() {
        show(EditUiState(isNew = true, title = "x"))
        composeRule.onNodeWithText(str(R.string.delete)).assertDoesNotExist()
    }

    private var hostState = EditUiState()

    /** Hosts [EditContent] with real state, reducing time edits with the same rules as the view model. */
    private fun showStateful(initial: EditUiState) {
        hostState = initial
        composeRule.setContent {
            var state by remember { mutableStateOf(initial) }
            hostState = state
            LidaTheme {
                EditContent(
                    state = state,
                    onTitleChange = {},
                    onKindChange = {},
                    onStatusChange = {},
                    onSeasonDecrement = {},
                    onSeasonIncrement = {},
                    onEpisodeDecrement = {},
                    onEpisodeIncrement = {},
                    onTimeShift = { d ->
                        val total = ((state.timestampSeconds ?: 0).toLong() + d)
                            .coerceIn(0L, MAX_TIMESTAMP_SECONDS.toLong()).toInt()
                        state = state.copy(timestampSeconds = total)
                    },
                    onTimeFieldChange = { f, t ->
                        state = state.copy(timestampSeconds = applyTimeField(state.timestampSeconds, f, t))
                    },
                    onTimeClear = { state = state.copy(timestampSeconds = null) },
                    onSave = {},
                    onDelete = {},
                    onBack = {},
                )
            }
        }
    }

    @Test
    fun stateful_tapLeftOfHoursThenType5_givesFiveHours() {
        showStateful(EditUiState(title = "x", timestampSeconds = 0))

        box(R.string.time_hours).assertTextEquals("0")
        box(R.string.time_hours).performTouchInput { click(centerLeft) }
        box(R.string.time_hours).performTextInput("5")

        box(R.string.time_hours).assertTextEquals("5")
        assertEquals(5, splitTimestamp(hostState.timestampSeconds!!).hours)
    }

    @Test
    fun stateful_minutesTyped7Then5_showsCap59() {
        showStateful(EditUiState(title = "x", timestampSeconds = 0))

        box(R.string.time_minutes).performClick()
        box(R.string.time_minutes).performTextInput("7")
        box(R.string.time_minutes).assertTextEquals("7")
        box(R.string.time_minutes).performTextInput("5")

        box(R.string.time_minutes).assertTextEquals("59")
        assertEquals(59, splitTimestamp(hostState.timestampSeconds!!).minutes)
    }

    @Test
    fun stateful_cappingToUnchangedValue_stillUpdatesTheBox() {
        showStateful(EditUiState(title = "x", timestampSeconds = 59 * 60))

        box(R.string.time_minutes).performClick()
        box(R.string.time_minutes).performTextInput("8")
        box(R.string.time_minutes).performTextInput("9")

        box(R.string.time_minutes).assertTextEquals("59")
    }

    @Test
    fun stateful_chipShiftWhileBoxFocused_updatesTheBox() {
        showStateful(EditUiState(title = "x", timestampSeconds = 0))

        box(R.string.time_minutes).performClick()
        clickText(R.string.time_shift_plus_5m)

        box(R.string.time_minutes).assertIsFocused()
        box(R.string.time_minutes).assertTextEquals("5")
        assertEquals(300, hostState.timestampSeconds)
    }
}
