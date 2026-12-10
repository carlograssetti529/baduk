package com.baduklens.app.feature.exam

import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExamOutcomeTest {

    private val course = ExamFixtures.repository()
    private val exam = runBlocking { ExamPapers.of(course, "first-exam")!! }
    private val levelTest = runBlocking { ExamPapers.of(course, ExamPapers.LEVEL_TEST)!! }

    /** A sitting of [paper] that is over, with these answers to its first questions. */
    private fun finished(paper: ExamPaper, vararg answers: Boolean): ExamSession {
        val fresh = paper.start(seed = 1)
        return fresh.copy(index = answers.size - 1, answers = answers.toList())
    }

    @Test
    fun `enough right answers pass the exam`() {
        val passed = ExamOutcomes.of(exam, finished(exam, true, false, true))
        assertEquals(2, passed.right)
        assertEquals(3, passed.of)
        assertEquals(2, passed.needed)
        assertEquals(true, passed.passed)
        assertNull(passed.level)

        assertEquals(false, ExamOutcomes.of(exam, finished(exam, false, false, true)).passed)
    }

    @Test
    fun `the lessons of the wrong answers are named, each once, in the order of the questions`() {
        val session = finished(exam, false, false, false)
        val expected = session.asked.mapNotNull { it.question.lessonId }.distinct()
        assertEquals(expected, ExamOutcomes.of(exam, session).repeat)
        assertEquals(emptyList<String>(), ExamOutcomes.of(exam, finished(exam, true, true, true)).repeat)
    }

    @Test
    fun `the level test finds the first level that went badly`() {
        val outcome = ExamOutcomes.of(levelTest, finished(levelTest, true, false))
        assertEquals(CourseLevel.BEGINNER, outcome.level)
        assertEquals(listOf(LevelRights(CourseLevel.BEGINNER, 1, 2)), outcome.perLevel)
        assertNull("nobody passes or fails a level test", outcome.passed)

        val second = ExamOutcomes.of(levelTest, finished(levelTest, true, true, false, true))
        assertEquals(CourseLevel.INTERMEDIATE, second.level)
        assertEquals(listOf(2, 1), second.perLevel.map { it.right })
    }

    @Test
    fun `every level answered well means the last level`() {
        val outcome = ExamOutcomes.of(levelTest, finished(levelTest, true, true, true, true))
        assertEquals(CourseLevel.INTERMEDIATE, outcome.level)
        assertEquals(4, outcome.right)
    }
}
