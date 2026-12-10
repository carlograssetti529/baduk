package com.baduklens.app.feature.training

import com.baduklens.app.data.play.Mistakes
import com.baduklens.app.feature.lesson.StepKind
import com.baduklens.app.feature.training.TrainingFixtures.at
import com.baduklens.core.course.PlayStep
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * An exercise made of a mistake from the learner's own game. In the game Black played A9 where
 * E4 took the white stone at E5, which White had just played (see [Mistakes.capture]).
 */
class OwnGameDrillTest {

    private val mistake = Mistakes.capture()
    private val item = OwnGameDrill.of(mistake)

    private fun shown(run: DrillRun) = TrainingUi.exercise(run, texts = null, isLast = false)

    @Test
    fun `a mistake becomes an exercise, filed under its game and its move`() {
        assertEquals("game:rs-7", item.key)
        assertEquals(mistake, item.own)
        assertEquals(mistake.position, (item.step as PlayStep).diagram.position)
        assertTrue("it has one try, like a question of an exam", item.oneTry)
        assertFalse(item.fromExam)
    }

    @Test
    fun `the engine's move is the right answer`() {
        val run = DrillRun.start(item).tap(at("E4"))

        assertTrue(run.isOver)
        assertEquals(true, run.clean)
        assertTrue(run.solved)
        assertEquals(true, shown(run).feedback?.isRight)
    }

    @Test
    fun `every move the engine found as good is right`() {
        val twoAnswers = OwnGameDrill.of(mistake.copy(better = listOf(at("E4"), at("C3"))))

        assertEquals(true, DrillRun.start(twoAnswers).tap(at("C3")).clean)
        assertEquals(true, DrillRun.start(twoAnswers).tap(at("E4")).clean)
    }

    @Test
    fun `another move is wrong, and there is no second try`() {
        val run = DrillRun.start(item).tap(at("C3"))

        assertTrue(run.isOver)
        assertEquals(false, run.clean)
        assertFalse(run.solved)
        assertSame(run, run.retry())
        assertSame(run, run.tap(at("E4")))
        assertEquals("the move of the game is as wrong as it was", false, DrillRun.start(item).tap(at("A9")).clean)
    }

    @Test
    fun `the board shows what happened in the game`() {
        val exercise = shown(DrillRun.start(item))

        assertEquals(StepKind.PLAY, exercise.kind)
        assertEquals(Stone.BLACK, exercise.learnerPlays)
        assertEquals("the learner's move in the game is crossed", mapOf(at("A9") to "×"), exercise.board!!.decorations.letters)
        assertEquals("the opponent's last stone is marked", at("E5"), exercise.board!!.decorations.lastMove)
        assertTrue(exercise.canSkip)
        assertNull(exercise.feedback)
    }

    @Test
    fun `after a wrong answer the engine's move has a ring`() {
        val exercise = shown(DrillRun.start(item).tap(at("C3")))

        assertEquals(setOf(at("E4")), exercise.board!!.decorations.attention)
        assertEquals("the stone the learner has just played is the last one now", at("C3"), exercise.board!!.decorations.lastMove)
        assertEquals(false, exercise.feedback?.isRight)
        assertTrue(exercise.canGoOn)
    }

    @Test
    fun `not knowing shows the engine's move and counts as a mistake`() {
        val run = DrillRun.start(item).skip()

        assertEquals(false, run.clean)
        assertEquals(setOf(at("E4")), shown(run).board!!.decorations.attention)
    }

    @Test
    fun `a pass that was a mistake has no cross on the board`() {
        val passed = mistake.copy(played = null)

        assertTrue(shown(DrillRun.start(OwnGameDrill.of(passed))).board!!.decorations.letters.isEmpty())
        assertEquals(OwnGameNote(moveNumber = 7, lost = 6.0, passed = true), OwnGameDrill.note(passed))
        assertEquals(OwnGameNote(moveNumber = 7, lost = 6.0, passed = false), OwnGameDrill.note(mistake))
    }
}
