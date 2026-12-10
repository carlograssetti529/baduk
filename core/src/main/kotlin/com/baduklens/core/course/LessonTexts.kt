package com.baduklens.core.course

/**
 * The words of one lesson in one language (`assets/course/<language>/<level>/<lesson>.txt`):
 * its title, one line about it, and the texts of every step under the step's name.
 */
class LessonTexts(private val text: KeyedText) {

    val title: String
        get() = text.top["title"].orEmpty()

    /** One sentence that says what the lesson is about. */
    val about: String
        get() = text.top["about"].orEmpty()

    /** The steps that have texts. */
    val stepIds: Set<String>
        get() = text.sections.keys

    /** The names of the texts of step [stepId], such as "ask", "right" and "wrong". */
    fun namesOf(stepId: String): Set<String> = text.sections[stepId]?.keys.orEmpty()

    /** The text called [name] of step [stepId]; `null` if it is missing or empty. */
    fun of(stepId: String, name: String): String? = text.sections[stepId]?.get(name)?.takeIf { it.isNotBlank() }

    companion object {
        /** @throws CourseFormatException if [text] is not written as [KeyedText] describes. */
        fun parse(text: String, file: String): LessonTexts = LessonTexts(KeyedTextParser.parse(text, file))
    }
}

/**
 * The names of the levels and chapters in one language (`assets/course/<language>/names.txt`):
 *
 *     level.beginner: Beginner
 *     level.beginner.about: From your first stone to your first whole game.
 *     chapter.first-steps: First steps
 */
class CourseNames(private val text: KeyedText) {

    fun level(level: CourseLevel): String? = text.top["level.${level.id}"]?.takeIf { it.isNotBlank() }

    /** One sentence about what the level teaches and whom it is for. */
    fun levelAbout(level: CourseLevel): String? = text.top["level.${level.id}.about"]?.takeIf { it.isNotBlank() }

    fun chapter(chapterId: String): String? = text.top["chapter.$chapterId"]?.takeIf { it.isNotBlank() }

    companion object {
        fun parse(text: String, file: String): CourseNames = CourseNames(KeyedTextParser.parse(text, file))
    }
}
