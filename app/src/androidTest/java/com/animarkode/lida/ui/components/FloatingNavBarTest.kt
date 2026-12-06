package com.animarkode.lida.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.ui.theme.LidaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FloatingNavBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun str(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private val destinations = listOf(
        NavDestination("a", R.string.nav_home, R.drawable.ic_home),
        NavDestination("b", R.string.nav_library, R.drawable.ic_library),
        NavDestination("c", R.string.nav_stats, R.drawable.ic_stats),
    )

    /** The pill snaps to whole pixels, so positions may differ by up to a pixel. */
    private val PX = 1f

    private fun indicator(): DpRect = composeRule.onNodeWithTag(NAV_INDICATOR_TAG).getUnclippedBoundsInRoot()
    private fun tab(label: Int): DpRect = composeRule.onNodeWithContentDescription(str(label)).getUnclippedBoundsInRoot()

    @Test
    fun indicator_slidesToTheSelectedTab() {
        var current by mutableStateOf("a")
        composeRule.setContent {
            LidaTheme { FloatingNavBar(destinations = destinations, current = current, onNavigate = { current = it }) }
        }
        assertEquals(tab(R.string.nav_home).left.value, indicator().left.value, PX)

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription(str(R.string.nav_stats)).performClick()
        composeRule.mainClock.advanceTimeBy(48)
        // Mid-slide the pill is between the tabs, not jumping straight to the end.
        val mid = indicator().left
        assertNotEquals(tab(R.string.nav_home).left, mid)
        assertNotEquals(tab(R.string.nav_stats).left, mid)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(tab(R.string.nav_stats).left.value, indicator().left.value, PX)
        composeRule.onNodeWithContentDescription(str(R.string.nav_stats)).assertIsSelected()
    }

    @Test
    fun indicator_keepsTabWidth_andNeverOvershoots() {
        var current by mutableStateOf("a")
        composeRule.setContent {
            LidaTheme { FloatingNavBar(destinations = destinations, current = current, onNavigate = { current = it }) }
        }
        val tabWidth = tab(R.string.nav_home).width.value
        val target = tab(R.string.nav_stats).left.value

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription(str(R.string.nav_stats)).performClick()
        // A calm slide: the pill moves as one piece and never passes the tab it is heading for.
        repeat(40) {
            composeRule.mainClock.advanceTimeByFrame()
            assertEquals(tabWidth, indicator().width.value, PX)
            assertTrue(indicator().left.value <= target + PX)
        }
    }

    @Test
    fun indicator_reachesTheTappedTab_within200ms() {
        var current by mutableStateOf("a")
        composeRule.setContent {
            LidaTheme { FloatingNavBar(destinations = destinations, current = current, onNavigate = { current = it }) }
        }

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription(str(R.string.nav_stats)).performClick()
        composeRule.mainClock.advanceTimeBy(200)

        // The pill should follow the finger, not trail behind it.
        assertEquals(tab(R.string.nav_stats).left.value, indicator().left.value, PX)
    }
}
