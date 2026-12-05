package com.animarkode.lida

import android.content.Context
import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class LocalizationTest {
    private fun inLocale(tag: String): Context {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val config = Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        return base.createConfigurationContext(config)
    }

    @Test
    fun english_isDefault() {
        assertEquals("Save", inLocale("en").getString(R.string.save))
        assertEquals("Not started", inLocale("en").getString(R.string.not_started))
        // A language we don't ship falls back to English.
        assertEquals("Save", inLocale("de").getString(R.string.save))
    }

    @Test
    fun ukrainian() {
        assertEquals("Зберегти", inLocale("uk").getString(R.string.save))
        assertEquals("Не почато", inLocale("uk").getString(R.string.not_started))
    }

    @Test
    fun polish() {
        assertEquals("Zapisz", inLocale("pl").getString(R.string.save))
        assertEquals("Nie rozpoczęto", inLocale("pl").getString(R.string.not_started))
    }

    private fun episodes(tag: String, n: Int) =
        inLocale(tag).resources.getQuantityString(R.plurals.stat_episodes, n)

    @Test
    fun ukrainian_episodesPlural() {
        assertEquals("Епізод", episodes("uk", 1))
        assertEquals("Епізоди", episodes("uk", 2))
        assertEquals("Епізодів", episodes("uk", 5))
    }

    @Test
    fun polish_episodesPlural() {
        assertEquals("Odcinek", episodes("pl", 1))
        assertEquals("Odcinki", episodes("pl", 2))
        assertEquals("Odcinków", episodes("pl", 5))
    }
}
