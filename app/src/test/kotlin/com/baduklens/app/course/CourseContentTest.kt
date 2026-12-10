package com.baduklens.app.course

import com.baduklens.app.TextFiles
import com.baduklens.app.data.AppLanguage
import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.CourseLibrary
import com.baduklens.core.course.LessonChecks
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The course has to be sound before it is shipped. These tests read it as it is in the source
 * folder (`src/main/assets/course`) and name what is wrong: a lesson without a file, a move the
 * rules do not allow, a text that is missing in one language.
 *
 * They also write `build/course-review.txt`: every board and every answer played out, for proofreading.
 */
class CourseContentTest {

    /** Unit tests run in the module's folder. */
    private val folder = File("src/main/assets/course")
    private val library = CourseLibrary { path -> File(folder, path).takeIf { it.isFile }?.readText() }
    private val outline = library.outline()

    /** The course speaks the languages of the app: "en", "es", "ko". */
    private val languages = AppLanguage.entries.mapNotNull { it.tag }.map { Locale.forLanguageTag(it).language }

    @Test
    fun `every lesson of the table of contents is there and can be played by the rules`() {
        assertTrue("the course has no lessons", outline.lessonIds.isNotEmpty())
        val problems = outline.lessonIds.flatMap { id ->
            val lesson = library.lesson(id) ?: return@flatMap listOf("$id: the lesson's file is missing")
            LessonChecks.problemsOf(lesson).map { "$id: $it" }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `every lesson has all its words in every language`() {
        val problems = ArrayList<String>()
        for (id in outline.lessonIds) {
            val lesson = library.lesson(id) ?: continue
            val level = outline.levelOf(id)!!
            for (language in languages) {
                val path = CourseLibrary.textsPath(language, level, id)
                if (!File(folder, path).isFile) {
                    problems += "$path is missing"
                    continue
                }
                problems += LessonChecks.textProblemsOf(lesson, library.texts(id, language)!!).map { "$path: $it" }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `a translation explains the same things as the English text`() {
        val problems = ArrayList<String>()
        for (id in outline.lessonIds) {
            val lesson = library.lesson(id) ?: continue
            val english = library.texts(id, CourseLibrary.FALLBACK) ?: continue
            for (language in languages - CourseLibrary.FALLBACK) {
                val translated = library.texts(id, language) ?: continue
                lesson.steps.filter { english.namesOf(it.id) != translated.namesOf(it.id) }
                    .forEach { problems += "$language/$id [${it.id}]: has ${translated.namesOf(it.id)}, English has ${english.namesOf(it.id)}" }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `every level and chapter has a name in every language`() {
        val problems = ArrayList<String>()
        for (language in languages) {
            assertTrue("$language/names.txt is missing", File(folder, CourseLibrary.namesPath(language)).isFile)
            val names = library.names(language)
            for (level in CourseLevel.entries) {
                if (names.level(level) == null) problems += "$language: level.${level.id} has no name"
                if (names.levelAbout(level) == null) problems += "$language: level.${level.id}.about is missing"
            }
            outline.levels.flatMap { it.chapters }.filter { names.chapter(it.id) == null }
                .forEach { problems += "$language: chapter.${it.id} has no name" }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `every level has lessons, and no file is left over`() {
        CourseLevel.entries.forEach { level -> assertNotNull("level ${level.id} is not in index.txt", outline.level(level)) }
        val known = HashSet<String>()
        known += CourseLibrary.INDEX
        languages.forEach { known += CourseLibrary.namesPath(it) }
        for (id in outline.lessonIds) {
            val level = outline.levelOf(id)!!
            known += CourseLibrary.lessonPath(level, id)
            languages.forEach { known += CourseLibrary.textsPath(it, level, id) }
        }
        val found = folder.walkTopDown().filter { it.isFile }.map { it.relativeTo(folder).invariantSeparatorsPath }.toSet()
        assertEquals("files the table of contents does not know", emptySet<String>(), found - known)
    }

    /** A lesson that says "press Scan board" must use the words that are on the button - in every language. */
    @Test
    fun `the lesson about the engine names the app's buttons as they are written on them`() {
        val buttons = listOf("analysis_scan", "analysis_think_deeper", "settings_playouts")
        val problems = languages.flatMap { language ->
            val labels = TextFiles.read(if (language == CourseLibrary.FALLBACK) "values" else "values-$language")
            val path = CourseLibrary.textsPath(language, CourseLevel.PRO, ENGINE_LESSON)
            val lesson = File(folder, path).takeIf { it.isFile }?.readText() ?: return@flatMap listOf("$path is missing")
            buttons.mapNotNull { name ->
                val label = labels[name]?.forms?.get("") ?: return@mapNotNull "$language: the app has no text \"$name\""
                "$path does not name the button \"$label\" ($name)".takeIf { label !in lesson }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `the review sheet is written`() {
        val sheet = File("build/course-review.txt")
        sheet.parentFile?.mkdirs()
        sheet.writeText(CourseReviewSheet.of(library))
        assertTrue(sheet.length() > 0)
    }

    private companion object {
        /** The lesson that sends the learner to the app's own buttons. */
        const val ENGINE_LESSON = "study-with-the-engine"
    }
}
