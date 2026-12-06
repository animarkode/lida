package com.animarkode.lida.feature.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.ui.theme.LidaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimeFieldsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun str(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private var seconds by mutableIntStateOf(0)

    private fun show(initial: Int) {
        seconds = initial
        composeRule.setContent { LidaTheme { TimeFields(seconds = seconds, onSecondsChange = { seconds = it }) } }
    }

    private fun field(label: Int) = composeRule.onNodeWithText(str(label))

    @Test
    fun everyFieldStartsAtZero() {
        show(0)
        field(R.string.time_hours).assertTextContains("0")
        field(R.string.time_minutes).assertTextContains("0")
        field(R.string.time_seconds).assertTextContains("0")
    }

    @Test
    fun fields_showTheHoursMinutesAndSecondsOfTheTime() {
        show(4360)
        field(R.string.time_hours).assertTextContains("1")
        field(R.string.time_minutes).assertTextContains("12")
        field(R.string.time_seconds).assertTextContains("40")
    }

    @Test
    fun typingEachField_composesTheTime() {
        show(0)
        field(R.string.time_hours).performTextReplacement("1")
        field(R.string.time_minutes).performTextReplacement("12")
        field(R.string.time_seconds).performTextReplacement("40")
        composeRule.waitForIdle()
        assertEquals(4360, seconds)
    }

    @Test
    fun aMinuteOver59_isNotTaken() {
        show(0)
        field(R.string.time_minutes).performTextReplacement("75")
        composeRule.waitForIdle()
        assertEquals(0, seconds)
    }
}
