package com.baduklens.app.feature.exam

import com.baduklens.app.feature.exam.ExamFixtures.CAPTURE
import com.baduklens.app.feature.exam.ExamFixtures.CHASE
import com.baduklens.app.feature.exam.ExamFixtures.COUNT
import com.baduklens.app.feature.exam.ExamFixtures.TEXTS
import com.baduklens.app.feature.exam.ExamFixtures.WEAKEST
import com.baduklens.app.feature.exam.ExamFixtures.at
import com.baduklens.app.feature.exam.ExamFixtures.sitting
import com.baduklens.app.feature.lesson.OptionMark
import com.baduklens.app.feature.lesson.StepKind
import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamUiTest {

    @Test
    fun `a question shows what it asks and waits for the answer`() {
        val ui = ExamUi.question(sitting(COUNT, WEAKEST), TEXTS)
        assertEquals(StepKind.QUIZ, ui.kind)
        assertEquals("How many?", ui.text)
        assertEquals(listOf("One", "Two", "Three"), ui.options.map { it.text })
        assertTrue(ui.options.all { it.enabled && it.mark == OptionMark.NONE })
        assertNull(ui.feedback)
        assertTrue(ui.canSkip)
        assertFalse(ui.canGoOn)
        assertFalse(ui.canGoBack)
    }

    @Test
    fun `after a wrong answer the right one is marked, and the explanation is shown`() {
        val ui = ExamUi.question(sitting(COUNT, WEAKEST).choose(3), TEXTS)
        assertEquals(listOf(OptionMark.NONE, OptionMark.RIGHT, OptionMark.WRONG), ui.options.map { it.mark })
        assertTrue(ui.options.none { it.enabled })
        assertEquals(false, ui.feedback?.isRight)
        assertEquals("Two, because of this.", ui.feedback?.text)
        assertFalse("an exam has one try", ui.feedback!!.canRetry || ui.feedback!!.canShowAnswer)
        assertFalse(ui.canSkip)
        assertTrue(ui.canGoOn)
        assertFalse("another question follows", ui.isLast)
    }

    @Test
    fun `the last question ends the sitting`() {
        assertTrue(ExamUi.question(sitting(COUNT).choose(2), TEXTS).isLast)
    }

    @Test
    fun `a wrong tap rings the right point`() {
        val ui = ExamUi.question(sitting(WEAKEST).tap(at("A1")), TEXTS)
        assertEquals(StepKind.TAP, ui.kind)
        assertEquals(setOf(at("E4")), ui.board!!.decorations.attention)
        assertEquals("It has one liberty.", ui.feedback?.text)
    }

    @Test
    fun `a wrong move rings the move that was right`() {
        val ui = ExamUi.question(sitting(CAPTURE).tap(at("A1")), TEXTS)
        assertEquals(StepKind.PLAY, ui.kind)
        assertEquals(setOf(at("E3")), ui.board!!.decorations.attention)
        assertEquals(false, ui.feedback?.isRight)
    }

    @Test
    fun `nothing is said about a move before its reply was shown`() {
        val waiting = sitting(CHASE).tap(at("D1"))
        val ui = ExamUi.question(waiting, TEXTS)
        assertNull(ui.feedback)
        assertFalse(ui.canGoOn)
        assertTrue("the ring would give the verdict away", ui.board!!.decorations.attention.isEmpty())
        assertEquals(false, ExamUi.question(waiting.replied(), TEXTS).feedback?.isRight)
    }

    @Test
    fun `the result of an exam names the lessons to look at again`() = runBlocking {
        val course = ExamFixtures.repository()
        val paper = ExamPapers.of(course, "first-exam")!!
        val outcome = ExamOutcome(right = 1, of = 3, needed = 2, passed = false, repeat = listOf("stones", "numbers"))
        val result = ExamUi.result(course, "en", paper, outcome)
        assertEquals(listOf(LessonLink("stones", "Stones"), LessonLink("numbers", "Numbers")), result.repeat)
        assertEquals(false, result.passed)
        assertNull(result.level)
    }

    @Test
    fun `the result of a level test names the level and every level that was asked`() = runBlocking {
        val course = ExamFixtures.repository()
        val paper = ExamPapers.of(course, ExamPapers.LEVEL_TEST)!!
        val rows = listOf(LevelRights(CourseLevel.BEGINNER, 2, 2), LevelRights(CourseLevel.INTERMEDIATE, 1, 2))
        val result = ExamUi.result(course, "en", paper, ExamOutcome(right = 3, of = 4, level = CourseLevel.INTERMEDIATE, perLevel = rows))
        val level = result.level!!
        assertEquals("Intermediate", level.name)
        assertFalse(level.topOfCourse)
        assertEquals(listOf(LevelRow("Beginner", 2, 2, enough = true), LevelRow("Intermediate", 1, 2, enough = false)), level.rows)

        val all = rows.map { it.copy(right = 2) }
        val top = ExamUi.result(course, "en", paper, ExamOutcome(right = 4, of = 4, level = CourseLevel.INTERMEDIATE, perLevel = all))
        assertTrue(top.level!!.topOfCourse)
    }
}
