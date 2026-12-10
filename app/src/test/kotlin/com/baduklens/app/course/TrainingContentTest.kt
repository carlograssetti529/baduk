package com.baduklens.app.course

import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.feature.training.TrainingDeck
import com.baduklens.core.course.CourseFiles
import com.baduklens.core.course.ExamChecks
import com.baduklens.core.course.PageStep
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The daily training asks the exercises of the course again. These tests read the course as it is
 * in the source folder and check that the training finds every exercise - and its words.
 */
class TrainingContentTest {

    private val library = CourseSource.library()
    private val outline = library.outline()
    private val repository = CourseRepository(CourseFiles { path -> File(CourseSource.folder, path).takeIf { it.isFile }?.readText() }, Dispatchers.Unconfined)

    /** What the training can ask a learner who has finished every lesson. */
    private val deck = runBlocking { TrainingDeck.of(repository, outline.lessonIds.toSet()) }

    @Test
    fun `a learner who has finished the course can train every exercise and every exam question`() {
        val exercises = outline.lessonIds.sumOf { id -> library.lesson(id)!!.steps.count { it !is PageStep } }
        val questions = outline.examIds.sumOf { id -> library.exam(id)!!.questions.size }
        assertEquals(exercises, deck.count { !it.fromExam })
        assertEquals(questions, deck.count { it.fromExam })
        assertTrue("the course has exercises", exercises > 0 && questions > 0)
    }

    /** The training remembers every exercise under its name: two with one name would share one memory. */
    @Test
    fun `no two exercises are filed under the same name`() {
        val twice = deck.groupBy { it.key }.filterValues { it.size > 1 }.keys
        assertEquals(emptySet<String>(), twice)
    }

    /** A name is stored as "name=box/day", one per line of a set: it must not break that. */
    @Test
    fun `the names can be stored`() {
        val odd = deck.map { it.key }.filter { key -> key.isBlank() || key.any { it == '\n' || it == '\r' } }
        assertEquals(emptyList<String>(), odd)
    }

    @Test
    fun `every exercise finds its question in every language`() {
        val problems = ArrayList<String>()
        for (language in CourseSource.languages) for (item in deck) {
            val texts = if (item.fromExam) library.examTexts(item.source, language) else library.texts(item.source, language)
            if (texts?.of(item.step.id, ExamChecks.ASK) == null) problems += "$language ${item.key}: no \"ask\" text"
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `a learner at the start of the course trains what they have finished, and nothing else`() {
        val first = outline.lessonIds.first()
        val start = runBlocking { TrainingDeck.of(repository, setOf(first)) }
        assertTrue(start.isNotEmpty())
        assertTrue(start.all { it.source == first || it.fromExam })
        assertTrue(start.size < deck.size)
    }
}
