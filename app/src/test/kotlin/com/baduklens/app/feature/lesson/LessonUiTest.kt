package com.baduklens.app.feature.lesson

import com.baduklens.app.feature.lesson.LessonFixtures.at
import com.baduklens.app.feature.lesson.LessonFixtures.sessionAt
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonUiTest {

    private fun stateOf(session: LessonSession): LessonUiState = LessonUi.of(session, LessonFixtures.TEXTS)

    private fun stepOf(session: LessonSession): StepUi = stateOf(session).step!!

    @Test
    fun `the screen knows the lesson's title and where the learner is`() {
        val state = stateOf(sessionAt(LessonFixtures.COUNT))
        assertEquals(LessonStatus.READY, state.status)
        assertEquals("A sample", state.title)
        assertEquals(3, state.stepNumber)
        assertEquals(7, state.stepCount)
        assertNull(state.end)
    }

    @Test
    fun `a page shows its headline and its paragraphs`() {
        val page = stepOf(sessionAt(LessonFixtures.INTRO))
        assertEquals(StepKind.PAGE, page.kind)
        assertEquals("Look", page.title)
        assertEquals("First paragraph.\n\nSecond paragraph.", page.text)
        assertNotNull(page.board)
        assertNull(page.feedback)
        assertFalse(page.canGoBack)
        assertTrue(page.canGoOn)
        assertFalse(page.isLast)
    }

    @Test
    fun `a page may have neither a board nor a headline`() {
        val page = stepOf(sessionAt(LessonFixtures.WORDS))
        assertNull(page.board)
        assertNull(page.title)
        assertEquals("Only words.", page.text)
        assertTrue(page.canGoBack)
    }

    @Test
    fun `a quiz marks the answer the learner picked`() {
        val start = stepOf(sessionAt(LessonFixtures.COUNT))
        assertEquals(StepKind.QUIZ, start.kind)
        assertEquals("How many?", start.text)
        assertEquals(listOf("One", "Two", "Three"), start.options.map { it.text })
        assertTrue(start.options.all { it.enabled && it.mark == OptionMark.NONE })

        val wrong = stepOf(sessionAt(LessonFixtures.COUNT).choose(3))
        assertEquals(listOf(OptionMark.NONE, OptionMark.NONE, OptionMark.WRONG), wrong.options.map { it.mark })
        assertEquals("the wrong answer cannot be picked again", listOf(true, true, false), wrong.options.map { it.enabled })
        assertEquals(Feedback(isRight = false, text = "No."), wrong.feedback)
        assertFalse(wrong.canGoOn)

        val right = stepOf(sessionAt(LessonFixtures.COUNT).choose(3).choose(2))
        assertEquals(listOf(OptionMark.NONE, OptionMark.RIGHT, OptionMark.NONE), right.options.map { it.mark })
        assertTrue("the question is answered", right.options.none { it.enabled })
        assertEquals(Feedback(isRight = true, text = "Yes."), right.feedback)
        assertTrue(right.canGoOn)
    }

    @Test
    fun `a problem says which colour the learner plays and offers its hint`() {
        val start = stepOf(sessionAt(LessonFixtures.CAPTURE))
        assertEquals(StepKind.PLAY, start.kind)
        assertEquals(Stone.BLACK, start.learnerPlays)
        assertNull("exercises have no headline", start.title)
        assertTrue(start.canAskForHint)
        assertNull(start.hint)

        val hinted = stepOf(sessionAt(LessonFixtures.CAPTURE).showHint())
        assertEquals("Look for its last liberty.", hinted.hint)
        assertFalse(hinted.canAskForHint)
        assertFalse("a step without a hint offers none", stepOf(sessionAt(LessonFixtures.CHASE)).canAskForHint)
    }

    @Test
    fun `a mistake is explained, by its own text if the lesson has one`() {
        val named = stepOf(sessionAt(LessonFixtures.CHASE).tap(at("D1")).replied())
        assertEquals(Feedback(false, "From this side White gets out at C2.", canRetry = true, canShowAnswer = true), named.feedback)

        val other = stepOf(sessionAt(LessonFixtures.CHASE).tap(at("G7")))
        assertEquals("That lets White go.", other.feedback?.text)
    }

    @Test
    fun `there is no verdict while the lesson's reply is on its way`() {
        assertNull(stepOf(sessionAt(LessonFixtures.CHASE).tap(at("D1"))).feedback)
    }

    @Test
    fun `once the answer is shown it is not offered again`() {
        val shown = sessionAt(LessonFixtures.CAPTURE).tap(at("A1")).showAnswer()
        assertTrue(stepOf(shown).answerShown)
        assertNull(stepOf(shown).feedback)

        val wrongAgain = stepOf(shown.tap(at("A1")))
        assertEquals(Feedback(false, "Not this one.", canRetry = true, canShowAnswer = false), wrongAgain.feedback)

        val solved = stepOf(shown.tap(at("E3")))
        assertEquals(Feedback(true, "Taken."), solved.feedback)
        assertFalse("a solved problem needs no pointer to the answer", solved.answerShown)
        assertFalse(solved.canAskForHint)
    }

    @Test
    fun `a tap where no stone is allowed is told to the learner`() {
        assertTrue(stepOf(sessionAt(LessonFixtures.CAPTURE).tap(at("E4"))).moveNotAllowed)
        assertFalse(stepOf(sessionAt(LessonFixtures.CAPTURE)).moveNotAllowed)
    }

    @Test
    fun `a wrong tap can be followed by another tap or by the answer`() {
        val wrong = stepOf(sessionAt(LessonFixtures.WEAKEST).tap(at("D4")))
        assertEquals(StepKind.TAP, wrong.kind)
        assertEquals(Feedback(false, "No.", canRetry = false, canShowAnswer = true), wrong.feedback)

        val shown = stepOf(sessionAt(LessonFixtures.WEAKEST).tap(at("D4")).showAnswer())
        assertTrue(shown.answerShown)
        assertTrue(shown.canGoOn)
    }

    @Test
    fun `the last step finishes the lesson, and the page after it is passed on`() {
        assertTrue(stepOf(sessionAt(LessonFixtures.CORNER)).isLast)

        val end = LessonEnd(lessonTitle = "A sample", nextId = "next", nextTitle = "The next one")
        assertEquals(end, LessonUi.of(sessionAt(LessonFixtures.CORNER), LessonFixtures.TEXTS, end).end)
    }
}
