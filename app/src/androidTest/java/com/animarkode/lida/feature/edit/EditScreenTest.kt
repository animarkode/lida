package com.animarkode.lida.feature.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.feature.edit.progress.MangaDraft
import com.animarkode.lida.feature.edit.progress.MovieDraft
import com.animarkode.lida.feature.edit.progress.ProgressDraft
import com.animarkode.lida.feature.edit.progress.SeriesDraft
import com.animarkode.lida.feature.edit.progress.TimedDraft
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
        state: EditUiState = EditUiState(title = "Ted Lasso", draft = SeriesDraft(season = 3, episode = 7, timestampSeconds = null)),
        onStatusChange: (Status) -> Unit = {},
        onPlatformChange: (String) -> Unit = {},
        onRatingChange: (Int) -> Unit = {},
        onDraftChange: (ProgressDraft) -> Unit = {},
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
                onStatusChange = onStatusChange,
                onPlatformChange = onPlatformChange,
                onRatingChange = onRatingChange,
                onNotesChange = {},
                onDraftChange = onDraftChange,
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
    fun steppers_reportTheSteppedDraft() {
        val drafts = mutableListOf<ProgressDraft>()
        show(onDraftChange = { drafts += it })

        clickDescribed(R.string.season_decrease)
        clickDescribed(R.string.season_increase)
        clickDescribed(R.string.episode_decrease)
        clickDescribed(R.string.episode_increase)

        assertEquals(
            listOf(
                SeriesDraft(2, 7, null),
                SeriesDraft(4, 7, null),
                SeriesDraft(3, 6, null),
                SeriesDraft(3, 8, null),
            ),
            drafts,
        )
    }

    @Test
    fun typeSegment_isGone() {
        show()

        composeRule.onNodeWithText(str(R.string.kind_movie)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.kind_series)).assertDoesNotExist()
    }

    @Test
    fun mangaDraft_showsVolumeChapterPageSteppers_andNoTimecode() {
        val drafts = mutableListOf<ProgressDraft>()
        show(EditUiState(title = "Berserk", draft = MangaDraft(volume = 2, chapter = 15, page = null)), onDraftChange = { drafts += it })

        composeRule.onNodeWithText(str(R.string.field_volume)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.field_chapter)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.field_page)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription(str(R.string.season_increase)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(str(R.string.time_hours)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.time_clear)).assertDoesNotExist()

        clickDescribed(R.string.volume_decrease)
        clickDescribed(R.string.chapter_increase)
        clickDescribed(R.string.page_decrease)
        clickDescribed(R.string.page_increase)

        assertEquals(
            listOf(
                MangaDraft(1, 15, null),
                MangaDraft(2, 16, null),
                MangaDraft(2, 15, null),
                MangaDraft(2, 15, 1),
            ),
            drafts,
        )
    }

    @Test
    fun steppers_showValuesOrDashWhenUnset() {
        show(EditUiState(title = "x", draft = SeriesDraft(season = 3, episode = null, timestampSeconds = null)))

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
        show(EditUiState(title = "Dune", draft = MovieDraft(timestampSeconds = null)))

        composeRule.onNodeWithContentDescription(str(R.string.season_increase)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(str(R.string.episode_increase)).assertDoesNotExist()
    }

    private fun box(id: Int) = composeRule.onNodeWithContentDescription(str(id))

    @Test
    fun timeBoxes_showSplitTimecode() {
        show(EditUiState(title = "x", draft = SeriesDraft(null, null, 4360)))

        box(R.string.time_hours).assertTextEquals("1")
        box(R.string.time_minutes).assertTextEquals("12")
        box(R.string.time_seconds).assertTextEquals("40")
    }

    @Test
    fun timeBoxes_zeroIsPadded_unsetIsEmpty() {
        show(EditUiState(title = "x", draft = SeriesDraft(null, null, 0)))
        box(R.string.time_hours).assertTextEquals("0")
        box(R.string.time_minutes).assertTextEquals("00")
        box(R.string.time_seconds).assertTextEquals("00")
    }

    @Test
    fun timeBoxes_unsetIsEmpty() {
        show(EditUiState(title = "x", draft = SeriesDraft(null, null, null)))
        box(R.string.time_hours).assertTextEquals("")
        box(R.string.time_minutes).assertTextEquals("")
        box(R.string.time_seconds).assertTextEquals("")
    }

    @Test
    fun timeBox_typingIntoFocusedBox_commitsTypedNumber() {
        val changes = mutableListOf<Pair<TimecodeField, String>>()
        show(EditUiState(title = "x", draft = SeriesDraft(null, null, 0)), onTimeFieldChange = { f, t -> changes += f to t })

        box(R.string.time_hours).performTextReplacement("5")

        assertEquals(TimecodeField.HOURS to "5", changes.last())
    }

    @Test
    fun timeBox_canBeClearedThenTyped() {
        val changes = mutableListOf<Pair<TimecodeField, String>>()
        show(EditUiState(title = "x", draft = SeriesDraft(null, null, 0)), onTimeFieldChange = { f, t -> changes += f to t })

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
        show(EditUiState(title = "x", draft = SeriesDraft(null, null, 0)), onTimeFieldChange = { f, t -> changes += f to t })

        box(R.string.time_seconds).performTextReplacement("12")
        box(R.string.time_seconds).performTextInput("3")

        assertEquals(TimecodeField.SECONDS to "12", changes.last())
        box(R.string.time_seconds).assertTextEquals("12")
    }

    @Test
    fun timeBox_nonDigitsAreIgnored() {
        val changes = mutableListOf<Pair<TimecodeField, String>>()
        show(EditUiState(title = "x", draft = SeriesDraft(null, null, 0)), onTimeFieldChange = { f, t -> changes += f to t })

        box(R.string.time_minutes).performTextReplacement("4")
        box(R.string.time_minutes).performTextInput("x")

        assertEquals(TimecodeField.MINUTES to "4", changes.last())
    }

    @Test
    fun saveButton_callsBack() {
        var saved = 0
        show(onSave = { saved++ })
        composeRule.onNodeWithText(str(R.string.save)).performClick()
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
        clickText(R.string.delete_entry)
        assertEquals(1, deleted)
    }

    @Test
    fun deleteButton_hiddenForNewItem() {
        show(EditUiState(isNew = true, title = "x"))
        composeRule.onNodeWithText(str(R.string.delete_entry)).assertDoesNotExist()
    }

    private fun quantity(id: Int, n: Int) =
        InstrumentationRegistry.getInstrumentation().targetContext.resources.getQuantityString(id, n, n)

    private fun star(n: Int) =
        composeRule.onNodeWithContentDescription(
            InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.rate_stars, n),
        )

    @Test
    fun errors_showFieldTextsAndFixCount_andBlockSave() {
        show(EditUiState(title = "", platform = "", titleError = true, platformError = true))

        composeRule.onNodeWithText(str(R.string.error_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.error_platform)).assertIsDisplayed()
        composeRule.onNodeWithText(quantity(R.plurals.fix_fields_to_save, 2)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.save)).assertIsNotEnabled()
    }

    @Test
    fun noErrors_hideFixMessage_andSaveIsEnabled() {
        show(EditUiState(title = "x", platform = "Max"))

        composeRule.onNodeWithText(quantity(R.plurals.fix_fields_to_save, 1)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.error_platform)).assertDoesNotExist()
        composeRule.onNodeWithText(str(R.string.save)).assertIsEnabled()
    }

    @Test
    fun singleError_usesSingularFixMessage() {
        show(EditUiState(title = "x", platformError = true))
        composeRule.onNodeWithText(quantity(R.plurals.fix_fields_to_save, 1)).assertIsDisplayed()
    }

    @Test
    fun starTap_callsBackWithItsNumber() {
        var rated: Int? = null
        show(onRatingChange = { rated = it })
        star(4).performScrollTo().performClick()
        assertEquals(4, rated)
    }

    @Test
    fun stars_onlyTheChosenStarIsSelected() {
        show(EditUiState(title = "x", platform = "Max", rating = 2))
        star(1).performScrollTo().assertIsNotSelected()
        star(2).assertIsSelected()
        star(3).assertIsNotSelected()
        star(5).assertIsNotSelected()
    }

    @Test
    fun stars_areExposedAsRadioButtons() {
        show(EditUiState(title = "x", platform = "Max", rating = 2))
        star(2).performScrollTo().assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton),
        )
    }

    @Test
    fun stars_nullRatingSelectsNone() {
        show(EditUiState(title = "x", platform = "Max", rating = null))
        star(1).performScrollTo().assertIsNotSelected()
        for (n in 2..5) star(n).assertIsNotSelected()
    }

    @Test
    fun starGroup_isNamedByTheRatingLabel() {
        show(EditUiState(title = "x", platform = "Max", rating = null))
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(str(R.string.label_rating))),
        ).performScrollTo().assertExists()
    }

    @Test
    fun platformField_reportsTypedText() {
        var typed = ""
        show(onPlatformChange = { typed = it })
        composeRule.onNodeWithText(str(R.string.field_platform)).performScrollTo().performTextInput("Max")
        assertEquals("Max", typed)
    }

    private var hostState = EditUiState()

    private val EditUiState.time: Int? get() = (draft as TimedDraft).timestampSeconds

    private fun EditUiState.withTime(seconds: Int?) = copy(draft = (draft as TimedDraft).withTime(seconds))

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
                    onStatusChange = {},
                    onPlatformChange = {},
                    onRatingChange = {},
                    onNotesChange = {},
                    onDraftChange = { state = state.copy(draft = it) },
                    onTimeShift = { d ->
                        val total = ((state.time ?: 0).toLong() + d)
                            .coerceIn(0L, MAX_TIMESTAMP_SECONDS.toLong()).toInt()
                        state = state.withTime(total)
                    },
                    onTimeFieldChange = { f, t -> state = state.withTime(applyTimeField(state.time, f, t)) },
                    onTimeClear = { state = state.withTime(null) },
                    onSave = {},
                    onDelete = {},
                    onBack = {},
                )
            }
        }
    }

    @Test
    fun stateful_tapLeftOfHoursThenType5_givesFiveHours() {
        showStateful(EditUiState(title = "x", draft = SeriesDraft(null, null, 0)))

        box(R.string.time_hours).assertTextEquals("0")
        box(R.string.time_hours).performTouchInput { click(centerLeft) }
        box(R.string.time_hours).performTextInput("5")

        box(R.string.time_hours).assertTextEquals("5")
        assertEquals(5, splitTimestamp(hostState.time!!).hours)
    }

    @Test
    fun stateful_minutesTyped7Then5_showsCap59() {
        showStateful(EditUiState(title = "x", draft = SeriesDraft(null, null, 0)))

        box(R.string.time_minutes).performClick()
        box(R.string.time_minutes).performTextInput("7")
        box(R.string.time_minutes).assertTextEquals("7")
        box(R.string.time_minutes).performTextInput("5")

        box(R.string.time_minutes).assertTextEquals("59")
        assertEquals(59, splitTimestamp(hostState.time!!).minutes)
    }

    @Test
    fun stateful_cappingToUnchangedValue_stillUpdatesTheBox() {
        showStateful(EditUiState(title = "x", draft = SeriesDraft(null, null, 59 * 60)))

        // The first edit (replacing the selected "59" with "5") ends the "replace on first edit" mode;
        // typing 9 then brings the state back to 59.
        box(R.string.time_minutes).performSemanticsAction(SemanticsActions.RequestFocus)
        box(R.string.time_minutes).performTextInput("5")
        box(R.string.time_minutes).performTextInput("9")
        box(R.string.time_minutes).assertTextEquals("59")
        // "5" is selected; typing 8 would give "89" while the state stays 59, so the box itself must clamp.
        box(R.string.time_minutes).performTextInputSelection(TextRange(0, 1))
        box(R.string.time_minutes).performTextInput("8")

        box(R.string.time_minutes).assertTextEquals("59")
        assertEquals(59, splitTimestamp(hostState.time!!).minutes)
    }

    @Test
    fun stateful_inputWhileSelectAllIsIntact_replacesWholeContent() {
        showStateful(EditUiState(title = "x", draft = SeriesDraft(null, null, 0)))

        // Focus without a tap, so the select-all applied on focus is still in place.
        box(R.string.time_hours).performSemanticsAction(SemanticsActions.RequestFocus)
        box(R.string.time_hours).assertIsFocused()
        box(R.string.time_hours).performTextInput("12")

        box(R.string.time_hours).assertTextEquals("12")
        assertEquals(12, splitTimestamp(hostState.time!!).hours)
    }

    @Test
    fun stateful_chipShiftWhileBoxFocused_updatesTheBox() {
        showStateful(EditUiState(title = "x", draft = SeriesDraft(null, null, 0)))

        box(R.string.time_minutes).performClick()
        clickText(R.string.time_shift_plus_5m)

        box(R.string.time_minutes).assertIsFocused()
        box(R.string.time_minutes).assertTextEquals("5")
        assertEquals(300, hostState.time)
    }
}
