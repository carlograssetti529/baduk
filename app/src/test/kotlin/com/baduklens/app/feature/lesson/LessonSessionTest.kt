package com.baduklens.app.feature.lesson

import com.baduklens.app.feature.lesson.LessonFixtures.at
import com.baduklens.app.feature.lesson.LessonFixtures.sessionAt
import com.baduklens.core.course.PlayOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonSessionTest {

    @Test
    fun `a page can be left at once, an exercise only when it is solved`() {
        val page = sessionAt(LessonFixtures.INTRO)
        assertTrue(page.canGoOn)
        assertNull(page.verdict)
        assertEquals(LessonFixtures.WORDS, page.next().index)

        val quiz = sessionAt(LessonFixtures.COUNT)
        assertFalse(quiz.canGoOn)
        assertSame("an unsolved exercise keeps the learner", quiz, quiz.next())
    }

    @Test
    fun `the first step has no step before it and a step the lesson does not have means the beginning`() {
        val first = sessionAt(LessonFixtures.INTRO)
        assertTrue(first.isFirstStep)
        assertSame(first, first.previous())
        assertEquals(0, sessionAt(99).index)
        assertEquals(0, sessionAt(-1).index)
        assertEquals(LessonFixtures.INTRO, sessionAt(LessonFixtures.WORDS).previous().index)
    }

    @Test
    fun `a quiz is solved by the right answer, after as many tries as it takes`() {
        val wrong = sessionAt(LessonFixtures.COUNT).choose(1)
        assertEquals(Verdict.WRONG, wrong.verdict)
        assertFalse(wrong.canGoOn)

        val right = wrong.choose(2)
        assertEquals(Verdict.RIGHT, right.verdict)
        assertTrue(right.canGoOn)
        assertSame("the answer stands", right, right.choose(3))
    }

    @Test
    fun `an answer the quiz does not have changes nothing`() {
        val quiz = sessionAt(LessonFixtures.COUNT)
        assertSame(quiz, quiz.choose(0))
        assertSame(quiz, quiz.choose(4))
        val page = sessionAt(LessonFixtures.INTRO)
        assertSame("a page has no answers", page, page.choose(1))
        assertSame("and nothing to tap", page, page.tap(at("E5")))
    }

    @Test
    fun `a tap step is solved by a tap on a right point`() {
        val wrong = sessionAt(LessonFixtures.WEAKEST).tap(at("D4"))
        assertEquals(Verdict.WRONG, wrong.verdict)
        assertFalse(wrong.canGoOn)

        val right = wrong.tap(at("E4"))
        assertEquals(Verdict.RIGHT, right.verdict)
        assertTrue(right.canGoOn)
        assertSame("the answer stands", right, right.tap(at("A1")))
    }

    @Test
    fun `a learner who gives up a tap step is shown the answer and may go on`() {
        val shown = sessionAt(LessonFixtures.WEAKEST).tap(at("D4")).showAnswer()
        assertNull(shown.verdict)
        assertTrue((shown.progress as StepProgress.Tap).revealed)
        assertTrue(shown.canGoOn)
    }

    @Test
    fun `a one-move problem is solved by its move`() {
        val solved = sessionAt(LessonFixtures.CAPTURE).tap(at("E3"))
        assertEquals(Verdict.RIGHT, solved.verdict)
        assertFalse("nobody answers the last move", (solved.progress as StepProgress.Play).awaitingReply)
        assertTrue(solved.canGoOn)
        assertSame("a solved problem ignores taps", solved, solved.tap(at("A1")))
    }

    @Test
    fun `the lesson's reply is shown after a moment, and the problem goes on`() {
        val played = sessionAt(LessonFixtures.CHASE).tap(at("C2"))
        val waiting = played.progress as StepProgress.Play
        assertTrue(waiting.awaitingReply)
        assertEquals(at("C2"), waiting.learnerMove)
        assertNull("no verdict while the reply is on its way", played.verdict)
        assertSame("taps wait for the reply", played, played.tap(at("E1")))

        val replied = played.replied()
        assertFalse((replied.progress as StepProgress.Play).awaitingReply)
        assertNull(replied.verdict)
        assertSame("the reply is shown only once", replied, replied.replied())

        val solved = replied.tap(at("E1"))
        assertEquals(Verdict.RIGHT, solved.verdict)
    }

    @Test
    fun `the verdict on a mistake waits for the lesson's reply`() {
        val played = sessionAt(LessonFixtures.CHASE).tap(at("D1"))
        assertNull(played.verdict)

        val wrong = played.replied()
        assertEquals(Verdict.WRONG, wrong.verdict)
        assertEquals("d1", (wrong.progress as StepProgress.Play).play.wrongName)
        assertFalse(wrong.canGoOn)
    }

    @Test
    fun `after a mistake the problem starts again, with or without the answer`() {
        val wrong = sessionAt(LessonFixtures.CAPTURE).tap(at("A1"))
        assertEquals(Verdict.WRONG, wrong.verdict)

        val again = wrong.retry().progress as StepProgress.Play
        assertEquals(PlayOutcome.SOLVING, again.play.outcome)
        assertNull(again.play.position.board[at("A1")])
        assertFalse(again.revealed)

        val shown = wrong.showAnswer()
        assertTrue((shown.progress as StepProgress.Play).revealed)
        assertFalse("the learner still plays the answer", shown.canGoOn)
        assertTrue("the answer stays in view after another mistake", (shown.tap(at("A1")).retry().progress as StepProgress.Play).revealed)
        assertEquals(Verdict.RIGHT, shown.tap(at("E3")).verdict)
    }

    @Test
    fun `a tap on the board after a mistake puts the stones back`() {
        val wrong = sessionAt(LessonFixtures.CHASE).tap(at("D1")).replied()
        assertEquals(Verdict.WRONG, wrong.verdict)

        val again = wrong.tap(at("C2"))
        assertEquals(wrong.retry(), again)
        assertNull("the tap only starts again; it is not played", (again.progress as StepProgress.Play).play.position.board[at("C2")])
        assertNull(again.verdict)
    }

    @Test
    fun `a tap where the rules allow no stone is not a move`() {
        val refused = sessionAt(LessonFixtures.CAPTURE).tap(at("E4")) // a stone is there
        val progress = refused.progress as StepProgress.Play
        assertNotNull(progress.play.notAllowed)
        assertNull(progress.learnerMove)
        assertFalse(progress.awaitingReply)
        assertNull(refused.verdict)
        assertEquals(Verdict.RIGHT, refused.tap(at("E3")).verdict)
    }

    @Test
    fun `a new step starts fresh, and the hint belongs to its step`() {
        val hinted = sessionAt(LessonFixtures.CAPTURE).showHint()
        assertTrue(hinted.hintShown)
        val next = hinted.tap(at("E3")).next()
        assertEquals(LessonFixtures.CHASE, next.index)
        assertFalse(next.hintShown)
        assertEquals(StepProgress.startOf(LessonFixtures.LESSON.steps[LessonFixtures.CHASE]), next.progress)
    }

    @Test
    fun `the lesson is complete when the learner is through with the last step`() {
        assertFalse(sessionAt(LessonFixtures.CHASE).isComplete)
        val last = sessionAt(LessonFixtures.CORNER)
        assertTrue(last.isLastStep)
        assertTrue(last.isComplete)
        assertSame("there is no step after the last", last, last.next())
    }
}
