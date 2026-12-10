package com.baduklens.app.feature.training

import com.baduklens.app.feature.training.TrainingFixtures.answered
import com.baduklens.app.feature.training.TrainingFixtures.at
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DrillRunTest {

    private fun start(key: String): DrillRun = DrillRun.start(TrainingFixtures.item(key))

    @Test
    fun `an exercise is open until it is answered`() {
        for (key in TrainingFixtures.ALL_KEYS) {
            val run = start(key)
            assertFalse(key, run.isOver)
            assertNull(key, run.clean)
            assertFalse(key, run.solved)
        }
    }

    @Test
    fun `a right answer at the first try is clean, whatever kind the exercise is`() {
        for (key in TrainingFixtures.ALL_KEYS) {
            val run = answered(start(key))
            assertTrue(key, run.isOver)
            assertEquals(key, true, run.clean)
            assertTrue(key, run.solved)
        }
    }

    @Test
    fun `an exercise of a lesson can be tried again after a mistake, but it is not clean any more`() {
        val wrong = answered(start("stones/count"), rightly = false)
        assertFalse("the exercise has to be solved", wrong.isOver)

        val right = answered(wrong.retry())
        assertTrue(right.isOver)
        assertEquals(false, right.clean)
        assertTrue("it was solved all the same", right.solved)
    }

    @Test
    fun `a hint costs the clean answer`() {
        val run = answered(start("stones/capture").showHint())
        assertEquals(false, run.clean)
        assertTrue(run.solved)
    }

    @Test
    fun `an answer the app has shown is not solved`() {
        val tapped = start("stones/weakest").showAnswer()
        assertTrue("a shown answer lets the learner go on", tapped.isOver)
        assertEquals(false, tapped.clean)
        assertFalse(tapped.solved)

        val played = answered(start("stones/capture").showAnswer())
        assertTrue(played.isOver)
        assertEquals(false, played.clean)
        assertFalse("playing the marked move is not solving the problem", played.solved)
    }

    @Test
    fun `a question of an exam has one try`() {
        val wrong = answered(start("first-exam#count"), rightly = false)
        assertTrue(wrong.isOver)
        assertEquals(false, wrong.clean)
        assertFalse(wrong.solved)
        assertSame("the answer stands", wrong, wrong.choose(2))
        assertSame(wrong, wrong.retry())
        assertSame(wrong, wrong.showAnswer())
    }

    @Test
    fun `not knowing a question of an exam is a mistake`() {
        val skipped = start("first-exam#weakest").skip()
        assertTrue(skipped.isOver)
        assertEquals(false, skipped.clean)
        assertFalse(skipped.solved)
    }

    @Test
    fun `an exercise of a lesson cannot be skipped`() {
        val run = start("stones/count")
        assertSame(run, run.skip())
    }

    @Test
    fun `a problem is over only when the reply to the learner's stone was shown`() {
        val wrong = start("first-exam#chase").tap(at("D1"))
        assertTrue(wrong.awaitingReply)
        assertFalse(wrong.isOver)

        val shown = wrong.replied()
        assertFalse(shown.awaitingReply)
        assertTrue(shown.isOver)
        assertEquals(false, shown.clean)
    }

    @Test
    fun `a tap that changes nothing gives the same run back`() {
        val over = answered(start("stones/count"))
        assertSame(over, over.choose(1))
        assertSame(over, over.replied())
    }
}
