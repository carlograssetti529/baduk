package com.baduklens.app.ui.text

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatsTest {

    private val english = Locale.US
    private val korean = Locale.forLanguageTag("ko")
    private val spanish = Locale.forLanguageTag("es")
    private val mexico = Locale.forLanguageTag("es-MX")

    /** Between the number and the "%" Spanish has a space that does not break the line; which one depends on the Java in use. */
    private fun String.withPlainSpaces() = replace(' ', ' ').replace(' ', ' ')

    @Test
    fun `English and Korean write a decimal point`() {
        listOf(english, korean).forEach { locale ->
            assertEquals("52.3%", Formats.percent(0.523, locale))
            assertEquals("100.0%", Formats.percent(1.0, locale))
            assertEquals("+1.2", Formats.signedPoints(1.23, locale))
            assertEquals("-0.5", Formats.signedPoints(-0.5, locale))
            assertEquals("1.2", Formats.points(-1.23, locale))
            assertEquals("6.5", Formats.number(6.5, locale))
            assertEquals("-0.5", Formats.number(-0.5, locale))
        }
    }

    @Test
    fun `Spanish writes a decimal comma, and a space before the percent sign`() {
        assertEquals("52,3 %", Formats.percent(0.523, spanish).withPlainSpaces())
        assertEquals("+1,2", Formats.signedPoints(1.23, spanish))
        assertEquals("1,2", Formats.points(-1.23, spanish))
        assertEquals("6,5", Formats.number(6.5, spanish))
        assertEquals("-0,5", Formats.number(-0.5, spanish))
    }

    @Test
    fun `Mexico writes Spanish numbers with a point`() {
        assertTrue(Formats.percent(0.523, mexico), Formats.percent(0.523, mexico).startsWith("52.3"))
        assertEquals("6.5", Formats.number(6.5, mexico))
    }

    @Test
    fun `a phone in a language the app has keeps its country`() {
        assertEquals(mexico, ShownLocale.of(textsTag = "es", window = listOf(mexico)))
        assertEquals(Locale.UK, ShownLocale.of(textsTag = "en-US", window = listOf(Locale.UK)))
        assertEquals(korean, ShownLocale.of(textsTag = "ko", window = listOf(korean)))
    }

    @Test
    fun `a phone in another language gets the numbers of the English texts it is shown`() {
        assertEquals(Locale.US, ShownLocale.of(textsTag = "en-US", window = listOf(Locale.FRANCE)))
    }

    @Test
    fun `a phone with two languages is shown its second one, with that one's country`() {
        // Android picks the Spanish texts for "French, then Mexican Spanish": the app has no French.
        assertEquals(mexico, ShownLocale.of(textsTag = "es", window = listOf(Locale.FRANCE, mexico)))
    }

    @Test
    fun `a text without a translation is shown in English`() {
        val text = Translated("The Go engine", mapOf("ko" to "바둑 엔진"))

        assertEquals("바둑 엔진", text.inLanguage("ko"))
        assertEquals("The Go engine", text.inLanguage("es"))
        assertEquals("The Go engine", text.inLanguage("en"))
    }
}
