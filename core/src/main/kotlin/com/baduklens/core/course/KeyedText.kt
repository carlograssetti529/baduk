package com.baduklens.core.course

/**
 * The texts of a course file, the way a translator writes them:
 *
 *     title: Liberties
 *     about: Stones need room to breathe.
 *
 *     [intro]
 *     text: A stone on the board needs empty points next to it.
 *       A line that begins with blanks goes on with the text above it.
 *
 *       An empty line in between starts a new paragraph.
 *
 * A name ("title", "text") stands at the very start of a line and ends with a colon. "[intro]"
 * starts the texts of the step called "intro". A line that starts with "#" is a comment.
 */
class KeyedText(
    /** The texts before the first "[...]". */
    val top: Map<String, String>,
    /** The texts under each "[...]", in the order of the file. */
    val sections: Map<String, Map<String, String>>,
)

object KeyedTextParser {

    private val SECTION = Regex("""^\[([a-z0-9-]+)]\s*$""")
    private val NAMED = Regex("""^([a-z0-9.-]+):(.*)$""")

    /**
     * @param file the name of the file, for the messages.
     * @throws CourseFormatException if a line is none of the things above.
     */
    fun parse(text: String, file: String): KeyedText {
        val top = LinkedHashMap<String, StringBuilder>()
        val sections = LinkedHashMap<String, LinkedHashMap<String, StringBuilder>>()
        var into = top
        var value: StringBuilder? = null
        var newParagraph = false

        text.removePrefix("﻿").lines().forEachIndexed { index, line ->
            fun fail(why: String): Nothing = throw CourseFormatException("$file, line ${index + 1}: $why")
            val section = SECTION.find(line)
            val named = NAMED.find(line)
            when {
                line.isBlank() -> newParagraph = true
                line.startsWith("#") -> Unit
                section != null -> {
                    val name = section.groupValues[1]
                    if (name in sections) fail("\"[$name]\" is in the file twice")
                    into = LinkedHashMap<String, StringBuilder>().also { sections[name] = it }
                    value = null
                }
                named != null -> {
                    val name = named.groupValues[1]
                    if (name in into) fail("\"$name\" is written twice")
                    value = StringBuilder(named.groupValues[2].trim()).also { into[name] = it }
                    newParagraph = false
                }
                line.first().isWhitespace() -> {
                    val current = value ?: fail("this line goes on with a text, but there is none above it")
                    if (current.isNotEmpty()) current.append(if (newParagraph) "\n\n" else " ")
                    current.append(line.trim())
                    newParagraph = false
                }
                else -> fail("a line must begin with a name and a colon (\"text: ...\"), or with blanks to go on with the text above")
            }
        }
        return KeyedText(
            top = top.mapValues { it.value.toString() },
            sections = sections.mapValues { (_, texts) -> texts.mapValues { it.value.toString() } },
        )
    }
}
