package com.animarkode.lida.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.ui.theme.LidaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AddKindSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun str(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun show(onPick: (Kind) -> Unit = {}) = composeRule.setContent {
        LidaTheme { AddKindSheet(onPick = onPick, onDismiss = {}) }
    }

    @Test
    fun showsOneOptionPerKind() {
        show()

        composeRule.onNodeWithText(str(R.string.add_choose_kind)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.kind_movie)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.kind_series)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.kind_manga)).assertIsDisplayed()
    }

    @Test
    fun pickingManga_reportsManga() {
        val picked = mutableListOf<Kind>()
        show(onPick = { picked += it })

        composeRule.onNodeWithText(str(R.string.kind_manga)).performClick()
        assertEquals(listOf(Kind.MANGA), picked)
    }
}
