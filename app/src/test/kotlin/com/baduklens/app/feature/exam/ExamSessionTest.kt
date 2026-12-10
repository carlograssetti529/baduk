package com.baduklens.app.feature.exam

import com.baduklens.app.feature.exam.ExamFixtures.CAPTURE
import com.baduklens.app.feature.exam.ExamFixtures.CHASE
import com.baduklens.app.feature.exam.ExamFixtures.COUNT
import com.baduklens.app.feature.exam.ExamFixtures.WEAKEST
import com.baduklens.app.feature.exam.ExamFixtures.at
import com.baduklens.app.feature.exam.ExamFixtures.sitting
import com.baduklens.app.feature.lesson.StepProgress
import com.baduklens.app.feature.lesson.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamSessionTest {

    @Test
    fun `a quiz has one try`() {
        val right = sitting(COUNT, WEAKEST).choose(2)
        assertEquals(listOf(true), right.answers)
        assertEquals(Verdict.RIGHT, right.verdict)
        assertSame("a second pick changes nothing", right, right.choose(1))

        val wrong = sitting(COUNT, WEAKEST).choose(3)
        assertEquals(listOf(false), wrong.answers)
        assertEquals(Verdict.WRONG, wrong.verdict)
        assertEquals(3, (wrong.progress as StepProgress.Quiz).chosen)
    }

    @Test
    fun `an answer that is not on the list is not an answer`() {
        val start = sitting(COUNT)
        assertSame(start, start.choose(4))
        assertSame(start, start.tap(at("E5")))
    }

    @Test
    fun `the next question comes only after an answer`() {
        val start = sitting(COUNT, WEAKEST)
        assertSame(start, start.next())
        val second = start.choose(2).next()
        assertEquals(1, second.index)
        assertFalse(second.isAnswered)
        assertNull(second.verdict)
    }

    @Test
    fun `a wrong tap shows where the right point was`() {
        val right = sitting(WEAKEST).tap(at("E4"))
        assertEquals(listOf(true), right.answers)
        assertFalse((right.progress as StepProgress.Tap).revealed)

        val wrong = sitting(WEAKEST).tap(at("A1"))
        assertEquals(listOf(false), wrong.answers)
        assertTrue((wrong.progress as StepProgress.Tap).revealed)
        assertSame("a second tap changes nothing", wrong, wrong.tap(at("E4")))
    }

    @Test
    fun `a problem of one move is answered by that move`() {
        val right = sitting(CAPTURE).tap(at("E3"))
        assertEquals(listOf(true), right.answers)
        assertEquals(Verdict.RIGHT, right.verdict)

        val wrong = sitting(CAPTURE).tap(at("A1"))
        assertEquals(listOf(false), wrong.answers)
        assertEquals("the move that was right is remembered", at("E3"), wrong.missed)
    }

    @Test
    fun `a move the rules do not allow is not an answer`() {
        val tried = sitting(CAPTURE).tap(at("E4")) // a stone is there already
        assertFalse(tried.isAnswered)
        assertTrue((tried.progress as StepProgress.Play).play.notAllowed != null)
        assertEquals(listOf(true), tried.tap(at("E3")).answers)
    }

    @Test
    fun `a problem of several moves goes on after the reply`() {
        val first = sitting(CHASE).tap(at("C2"))
        assertFalse("one right move is not the answer yet", first.isAnswered)
        assertTrue((first.progress as StepProgress.Play).awaitingReply)
        assertSame("no stone is played before the reply was shown", first, first.tap(at("E1")))

        val solved = first.replied().tap(at("E1"))
        assertEquals(listOf(true), solved.answers)
        assertEquals(Verdict.RIGHT, solved.verdict)
    }

    @Test
    fun `a wrong move ends a problem at once, also in the middle`() {
        val late = sitting(CHASE).tap(at("C2")).replied().tap(at("A9"))
        assertEquals(listOf(false), late.answers)
        assertEquals(at("E1"), late.missed)
    }

    @Test
    fun `the verdict on a wrong move waits until the reply was shown`() {
        val wrong = sitting(CHASE).tap(at("D1"))
        assertEquals(listOf(false), wrong.answers)
        assertNull(wrong.verdict)
        assertEquals(Verdict.WRONG, wrong.replied().verdict)
        assertEquals(at("C2"), wrong.missed)
    }

    @Test
    fun `not knowing counts as a wrong answer and shows the right one`() {
        assertEquals(listOf(false), sitting(COUNT).skip().answers)
        assertTrue((sitting(WEAKEST).skip().progress as StepProgress.Tap).revealed)
        val problem = sitting(CAPTURE).skip()
        assertEquals(Verdict.WRONG, problem.verdict)
        assertEquals(at("E3"), problem.missed)
        assertSame("an answered question cannot be skipped", problem, problem.skip())
    }

    @Test
    fun `the sitting is over after the last question`() {
        val last = sitting(COUNT, WEAKEST).choose(2).next()
        assertFalse(last.isOver)
        val done = last.tap(at("E4"))
        assertTrue(done.isOver)
        assertSame(done, done.next())
        assertEquals(listOf(true, true), done.answers)
    }

    @Test
    fun `a level test stops after a block that went badly`() {
        fun blocks() = sitting(COUNT, COUNT, COUNT, COUNT).copy(blockSize = 2, blockNeeded = 2)
        val good = blocks().choose(2).next().choose(2)
        assertFalse("both answers of the first block were right: the test goes on", good.isOver)
        val bad = blocks().choose(2).next().choose(1)
        assertTrue("one of two is not enough", bad.isOver)
        assertSame(bad, bad.next())
        val early = blocks().choose(1)
        assertFalse("a block is judged when it is complete", early.isOver)
    }
}
