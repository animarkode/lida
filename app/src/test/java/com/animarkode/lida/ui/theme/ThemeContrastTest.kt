package com.animarkode.lida.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun pairs(s: ColorScheme): Map<String, Pair<Color, Color>> = mapOf(
        "primary/onPrimary" to (s.primary to s.onPrimary),
        "primaryContainer/onPrimaryContainer" to (s.primaryContainer to s.onPrimaryContainer),
        "secondaryContainer/onSecondaryContainer" to (s.secondaryContainer to s.onSecondaryContainer),
        "tertiary/onTertiary" to (s.tertiary to s.onTertiary),
        "tertiaryContainer/onTertiaryContainer" to (s.tertiaryContainer to s.onTertiaryContainer),
        "surface/onSurface" to (s.surface to s.onSurface),
        "surface/onSurfaceVariant" to (s.surface to s.onSurfaceVariant),
        "surfaceContainer/onSurfaceVariant" to (s.surfaceContainer to s.onSurfaceVariant),
        "errorContainer/onErrorContainer" to (s.errorContainer to s.onErrorContainer),
        "surface/error" to (s.surface to s.error),
    )

    private fun assertAll(name: String, scheme: ColorScheme) {
        pairs(scheme).forEach { (label, p) ->
            val ratio = contrast(p.first, p.second)
            assertTrue("$name $label contrast $ratio < 4.5", ratio >= 4.5)
        }
    }

    @Test
    fun darkSchemeMeetsWcagAa() = assertAll("dark", LidaDarkColorScheme)

    @Test
    fun lightSchemeMeetsWcagAa() = assertAll("light", LidaLightColorScheme)
}
