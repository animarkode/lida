package com.animarkode.lida.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.animarkode.lida.ui.theme.LidaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenScaffoldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun colorOf(text: String): Color {
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(text).fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.single().layoutInput.style.color
    }

    private fun assertOnSurface(dark: Boolean) {
        var expected = Color.Unspecified
        composeRule.setContent {
            LidaTheme(darkTheme = dark) {
                expected = MaterialTheme.colorScheme.onSurface
                ScreenScaffold(title = "Title") { Text("Body") }
            }
        }
        assertEquals(expected, colorOf("Title"))
        assertEquals(expected, colorOf("Body"))
    }

    @Test
    fun titleAndLooseContent_useOnSurface_dark() = assertOnSurface(dark = true)

    @Test
    fun titleAndLooseContent_useOnSurface_light() = assertOnSurface(dark = false)
}
