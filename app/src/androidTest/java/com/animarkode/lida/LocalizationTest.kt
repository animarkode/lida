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
        assertEquals("Start E1", inLocale("en").getString(R.string.start_episode))
        // A language we don't ship falls back to English.
        assertEquals("Save", inLocale("de").getString(R.string.save))
    }

    @Test
    fun ukrainian() {
        assertEquals("Зберегти", inLocale("uk").getString(R.string.save))
        assertEquals("Почати з E1", inLocale("uk").getString(R.string.start_episode))
    }

    @Test
    fun polish() {
        assertEquals("Zapisz", inLocale("pl").getString(R.string.save))
        assertEquals("Zacznij od E1", inLocale("pl").getString(R.string.start_episode))
    }

    private fun fixFields(tag: String, n: Int) =
        inLocale(tag).resources.getQuantityString(R.plurals.fix_fields_to_save, n, n)

    @Test
    fun ukrainian_fixFieldsPlural() {
        assertEquals("Виправ 1 поле, щоб зберегти", fixFields("uk", 1))
        assertEquals("Виправ 2 поля, щоб зберегти", fixFields("uk", 2))
        assertEquals("Виправ 5 полів, щоб зберегти", fixFields("uk", 5))
    }

    @Test
    fun polish_fixFieldsPlural() {
        assertEquals("Popraw 1 pole, aby zapisać", fixFields("pl", 1))
        assertEquals("Popraw 2 pola, aby zapisać", fixFields("pl", 2))
        assertEquals("Popraw 5 pól, aby zapisać", fixFields("pl", 5))
    }
}
