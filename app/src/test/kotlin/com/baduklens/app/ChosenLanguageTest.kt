package com.baduklens.app

import com.baduklens.app.data.AppLanguage
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChosenLanguageTest {

    private val mexico = Locale.forLanguageTag("es-MX")

    @Test
    fun `the phone's language needs nothing from the app`() {
        assertNull(ChosenLanguage.localeFor(AppLanguage.SYSTEM, listOf(Locale.FRANCE)))
    }

    @Test
    fun `a chosen language is shown whatever the phone speaks`() {
        assertEquals(Locale.forLanguageTag("ko"), ChosenLanguage.localeFor(AppLanguage.KOREAN, listOf(Locale.US)))
        assertEquals(Locale.forLanguageTag("es"), ChosenLanguage.localeFor(AppLanguage.SPANISH, listOf(Locale.KOREA, Locale.US)))
        assertEquals(Locale.US, ChosenLanguage.localeFor(AppLanguage.ENGLISH, listOf(Locale.KOREA)))
    }

    @Test
    fun `the phone's own kind of the chosen language is kept`() {
        assertEquals(mexico, ChosenLanguage.localeFor(AppLanguage.SPANISH, listOf(Locale.US, mexico)))
        assertEquals(Locale.UK, ChosenLanguage.localeFor(AppLanguage.ENGLISH, listOf(Locale.UK)))
    }

    @Test
    fun `every language of the settings is one Android can name`() {
        AppLanguage.entries.filter { it != AppLanguage.SYSTEM }.forEach { language ->
            assertEquals("$language", language.tag, language.locale?.toLanguageTag())
            assertEquals("$language is named in its own words", false, language.ownName.isNullOrBlank())
        }
    }
}
