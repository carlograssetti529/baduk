package com.baduklens.app

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** One text of one language. A plain text has the single form ""; a plural has a form per quantity ("one", "other"). */
internal data class TextEntry(val file: String, val isPlural: Boolean, val forms: Map<String, String>)

/** Reads the app's text files as they are in the source folder, for [TranslationsTest]. */
internal object TextFiles {

    /** Unit tests run in the module's folder, so this is `app/src/main/res`. */
    val RES = File("src/main/res")

    /** The folders that hold texts: `values` (English) and one `values-xx` per translation. */
    fun folders(): List<String> =
        RES.listFiles().orEmpty().filter { File(it, "strings.xml").isFile }.map { it.name }.sorted()

    /** All texts of one folder, by name. */
    fun read(folder: String): Map<String, TextEntry> {
        val files = File(RES, folder).listFiles().orEmpty().filter { it.name.startsWith("strings") }.sortedBy { it.name }
        return files.flatMap { file -> elements(file).mapNotNull { entryOf(it, file.name) } }.toMap()
    }

    /** The placeholders of a text, like `%1$s` and `%d`. A language may use one twice ("19 by 19") or once ("19줄"). */
    fun placeholders(text: String): Set<String> = PLACEHOLDER.findAll(text).map { it.value }.toSortedSet()

    /** The child elements of an XML file's root. */
    fun elements(file: File): List<Element> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement.childNodes
        return (0 until nodes.length).map(nodes::item).filterIsInstance<Element>()
    }

    private fun entryOf(element: Element, file: String): Pair<String, TextEntry>? {
        val name = element.getAttribute("name")
        return when (element.tagName) {
            "string" -> name to TextEntry(file, isPlural = false, forms = mapOf("" to element.textContent))
            "plurals" -> {
                val items = element.getElementsByTagName("item")
                val forms = (0 until items.length).map { items.item(it) as Element }
                name to TextEntry(file, isPlural = true, forms = forms.associate { it.getAttribute("quantity") to it.textContent })
            }
            else -> null
        }
    }

    private val PLACEHOLDER = Regex("""%(\d+\$)?[sd]""")
}
