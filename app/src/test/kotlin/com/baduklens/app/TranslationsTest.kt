package com.baduklens.app

import com.baduklens.app.data.AppLanguage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The app has to be complete in every language. These tests read the text files themselves
 * (the `strings` files in `src/main/res/values` and in every `values-xx`) and name what is missing,
 * so a text added in English only cannot go unnoticed.
 */
class TranslationsTest {

    /**
     * Folder name -> language tag, as the settings know them. "values" is English; Android writes
     * the tag "pt-BR" as the folder "values-pt-rBR".
     */
    private val folderOf: Map<String, String> = AppLanguage.entries.mapNotNull { it.tag }
        .associateBy { tag -> if (tag == AppLanguage.ENGLISH.tag) "values" else "values-" + tag.replace("-", "-r") }

    private val english = TextFiles.read("values")
    private val translations = (folderOf.keys - "values").associateWith(TextFiles::read)

    @Test
    fun `the text folders are the languages of the settings`() {
        assertEquals("add the language to AppLanguage.kt, or its folder to res/", folderOf.keys.sorted(), TextFiles.folders())
    }

    @Test
    fun `every language has every text, in the same file`() {
        translations.forEach { (folder, texts) ->
            assertEquals("texts missing in $folder", emptySet<String>(), english.keys - texts.keys)
            assertEquals("texts in $folder that English does not have", emptySet<String>(), texts.keys - english.keys)
            val moved = english.keys.filter { english.getValue(it).file != texts.getValue(it).file }
            assertEquals("texts of $folder that are in another file than in English", emptyList<String>(), moved)
        }
    }

    @Test
    fun `a translation fills in the same things as the English text`() {
        translations.forEach { (folder, texts) ->
            english.forEach { (name, original) ->
                val translated = texts[name] ?: return@forEach
                assertEquals("$folder/$name: plural or not", original.isPlural, translated.isPlural)
                assertTrue("$folder/$name has no form for all other numbers", !translated.isPlural || "other" in translated.forms)
                val last = if (original.isPlural) "other" else ""
                assertEquals(
                    "$folder/$name: placeholders",
                    TextFiles.placeholders(original.forms.getValue(last)),
                    TextFiles.placeholders(translated.forms.getValue(last)),
                )
                // "one stone" may leave the number out; no form may use something English never fills in.
                val known = original.forms.values.flatMap(TextFiles::placeholders).toSet()
                translated.forms.forEach { (form, text) ->
                    assertTrue("$folder/$name [$form]: unknown placeholder", known.containsAll(TextFiles.placeholders(text)))
                    assertTrue("$folder/$name [$form] is empty", text.isNotBlank())
                }
            }
        }
    }

    @Test
    fun `the text in the narrow column of the list of moves is no longer than the English one`() {
        // "1600 playouts" stands in a column of fixed width (CandidateList.kt); a longer text breaks the row.
        val room = english.getValue("analysis_visits").forms.getValue("").length
        translations.forEach { (folder, texts) ->
            val text = texts.getValue("analysis_visits").forms.getValue("")
            assertTrue("$folder/analysis_visits \"$text\" is longer than $room letters", text.length <= room)
        }
    }

    @Test
    fun `every folder names its own language`() {
        folderOf.forEach { (folder, tag) ->
            val texts = if (folder == "values") english else translations.getValue(folder)
            assertEquals("language_tag in $folder/strings.xml", tag, texts.getValue("language_tag").forms.getValue(""))
        }
    }

    @Test
    fun `the phone is told about every language`() {
        val listed = TextFiles.elements(File(TextFiles.RES, "xml/locales_config.xml")).map { it.getAttribute("android:name") }
        assertEquals("res/xml/locales_config.xml", folderOf.values.sorted(), listed.sorted())
    }

    @Test
    fun `the build packs the libraries' own texts in the app's languages only`() {
        val script = File("build.gradle.kts").readText()
        val list = Regex("""localeFilters \+= listOf\(([^)]*)\)""").find(script)?.groupValues?.get(1).orEmpty()
        val packed = Regex("\"([^\"]+)\"").findAll(list).map { it.groupValues[1] }.toSet()
        assertEquals("localeFilters in app/build.gradle.kts", folderOf.values.map { it.substringBefore('-') }.toSet(), packed)
    }

    @Test
    fun `the list of licences says in every language what each software is for`() {
        val list = File("src/main/assets/licenses/index.json").readText()
        val entries = Regex("\"usedFor\":").findAll(list).count()
        assertTrue("no licences found", entries > 0)
        (folderOf.values - AppLanguage.ENGLISH.tag!!).forEach { tag ->
            assertEquals("\"usedFor_$tag\" lines in licenses/index.json", entries, Regex("\"usedFor_$tag\":").findAll(list).count())
        }
    }
}
