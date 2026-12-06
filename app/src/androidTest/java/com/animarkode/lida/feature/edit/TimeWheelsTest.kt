package com.animarkode.lida.feature.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.ui.theme.LidaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimeWheelsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun str(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private var seconds by mutableIntStateOf(0)

    private fun show(initial: Int) {
        seconds = initial
        composeRule.setContent { LidaTheme { TimeWheels(seconds = seconds, onSecondsChange = { seconds = it }) } }
    }

    private fun wheel(label: Int) = composeRule.onNodeWithContentDescription(str(label))

    private fun shows(value: Int) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "%02d".format(value))

    @Test
    fun wheels_showTheHoursMinutesAndSecondsOfTheTime() {
        show(4360)
        wheel(R.string.time_hours).assert(shows(1))
        wheel(R.string.time_minutes).assert(shows(12))
        wheel(R.string.time_seconds).assert(shows(40))
    }

    @Test
    fun settingEachWheel_composesTheTime() {
        show(0)
        wheel(R.string.time_hours).performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        wheel(R.string.time_minutes).performSemanticsAction(SemanticsActions.SetProgress) { it(12f) }
        wheel(R.string.time_seconds).performSemanticsAction(SemanticsActions.SetProgress) { it(40f) }
        composeRule.waitForIdle()
        assertEquals(4360, seconds)
    }

    @Test
    fun aTimeSetFromOutside_turnsTheWheels() {
        show(4360)
        seconds = 0
        composeRule.waitForIdle()
        wheel(R.string.time_hours).assert(shows(0))
        wheel(R.string.time_minutes).assert(shows(0))
        wheel(R.string.time_seconds).assert(shows(0))
    }

    @Test
    fun swipingAWheelUp_movesToALaterValue() {
        show(0)
        wheel(R.string.time_minutes).performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        assertTrue("minutes moved: $seconds", seconds >= 60 && seconds % 60 == 0)
    }
}
