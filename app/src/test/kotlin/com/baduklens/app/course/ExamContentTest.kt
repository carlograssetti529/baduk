package com.baduklens.app.course

import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.CourseLibrary
import com.baduklens.core.course.ExamChecks
import com.baduklens.core.course.QuizStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The exams have to be sound before they are shipped, like the lessons (see [CourseContentTest]).
 * These tests read them as they are in the source folder and name what is wrong.
 */
class ExamContentTest {

    private val library = CourseSource.library()
    private val outline = library.outline()
    private val languages = CourseSource.languages

    @Test
    fun `every level has an exam`() {
        val without = CourseLevel.entries.filter { outline.level(it)?.exam == null }.map { it.id }
        assertEquals("levels without an \"exam\" line in index.txt", emptyList<String>(), without)
    }

    @Test
    fun `every exam is there, can be played by the rules, and names lessons that exist`() {
        val lessons = outline.lessonIds.toSet()
        val problems = outline.examIds.flatMap { id ->
            val exam = library.exam(id) ?: return@flatMap listOf("$id: the exam's file is missing")
            ExamChecks.problemsOf(exam, lessons).map { "$id: $it" }
        }
        assertEquals(emptyList<String>(), problems)
    }

    /** A wrong answer sends the learner back to a lesson, so every question has one - of its own level or an easier one. */
    @Test
    fun `every question belongs to a lesson the learner has met`() {
        val problems = ArrayList<String>()
        for (id in outline.examIds) {
            val level = outline.levelOfExam(id)!!
            for (question in library.exam(id)?.questions.orEmpty()) {
                val lessonLevel = question.lessonId?.let(outline::levelOf)
                when {
                    question.lessonId == null -> problems += "$id [${question.id}]: \"from\" is missing"
                    lessonLevel != null && lessonLevel > level -> problems += "$id [${question.id}]: lesson \"${question.lessonId}\" is taught later, in ${lessonLevel.id}"
                }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    /** The level test takes a few questions of every exam, so none may be too small - and a sitting should not ask everything there is. */
    @Test
    fun `every exam has more questions than one sitting asks`() {
        val problems = outline.examIds.mapNotNull { id ->
            val exam = library.exam(id) ?: return@mapNotNull null
            when {
                exam.asked < MIN_ASKED -> "$id: a sitting asks ${exam.asked} questions; at least $MIN_ASKED are needed"
                exam.questions.size <= exam.asked -> "$id: ${exam.questions.size} questions for a sitting of ${exam.asked}: every sitting would be the same"
                else -> null
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `every exam has all its words in every language`() {
        val problems = ArrayList<String>()
        for (id in outline.examIds) {
            val exam = library.exam(id) ?: continue
            for (language in languages) {
                val path = CourseLibrary.examTextsPath(language, id)
                if (!CourseSource.has(path)) {
                    problems += "$path is missing"
                    continue
                }
                problems += ExamChecks.textProblemsOf(exam, library.examTexts(id, language)!!).map { "$path: $it" }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `a translated exam has the same texts as the English one`() {
        val problems = ArrayList<String>()
        for (id in outline.examIds) {
            val exam = library.exam(id) ?: continue
            val english = library.examTexts(id, CourseLibrary.FALLBACK) ?: continue
            for (language in languages - CourseLibrary.FALLBACK) {
                val translated = library.examTexts(id, language) ?: continue
                exam.questions.filter { english.namesOf(it.id) != translated.namesOf(it.id) }
                    .forEach { problems += "$language/$id [${it.id}]: has ${translated.namesOf(it.id)}, English has ${english.namesOf(it.id)}" }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    /** The answers of a quiz must not give the right one away by their place: it should not always be the same number. */
    @Test
    fun `the right answers of the quizzes are spread over the places`() {
        for (id in outline.examIds) {
            val answers = library.exam(id)?.questions.orEmpty().mapNotNull { (it.step as? QuizStep)?.answer }
            if (answers.size < 4) continue
            val most = answers.groupingBy { it }.eachCount().values.max()
            assertTrue("$id: $most of ${answers.size} quiz answers are in the same place", most * 4 <= answers.size * 3)
        }
    }

    private companion object {
        /** The level test asks five questions of every level. */
        const val MIN_ASKED = 5
    }
}
