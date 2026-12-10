package com.baduklens.app.feature.training

import com.baduklens.app.feature.training.TrainingFixtures.answered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingSessionTest {

    private fun session(vararg keys: String) = TrainingSession(keys.map(TrainingFixtures::item))

    /** The learner answers the exercise on the screen at the first try: rightly or not. */
    private fun TrainingSession.answer(rightly: Boolean = true): TrainingSession = act { answered(it, rightly) }

    private val TrainingSession.onScreen: String
        get() = run.item.key

    @Test
    fun `a session asks its exercises one after another`() {
        val start = session("numbers/sum", "stones/count")
        assertEquals("numbers/sum", start.onScreen)
        assertSame("an open exercise cannot be passed over", start, start.next())

        val second = start.answer().next()
        assertEquals("stones/count", second.onScreen)
        assertFalse(second.isComplete)

        val end = second.answer()
        assertTrue(end.isComplete)
        assertSame("after the last exercise nothing follows", end, end.next())
    }

    @Test
    fun `a right answer at the first try is noted and counts as solved`() {
        val after = session("numbers/sum", "stones/count").answer()
        assertEquals(mapOf("numbers/sum" to true), after.results)
        assertEquals(1, after.solved)
        assertEquals("nothing is asked again", 2, after.queue.size)
    }

    @Test
    fun `an exercise that went wrong is asked once more at the end`() {
        val missed = session("first-exam#count", "numbers/sum").answer(rightly = false)
        assertEquals(mapOf("first-exam#count" to false), missed.results)
        assertEquals(0, missed.solved)
        assertEquals(listOf("first-exam#count", "numbers/sum", "first-exam#count"), missed.queue.map { it.key })

        val again = missed.next().answer().next()
        assertEquals("first-exam#count", again.onScreen)
        assertFalse("the exercise starts afresh", again.run.isOver)

        val end = again.answer()
        assertTrue(end.isComplete)
        assertEquals("what counts is the first try", mapOf("first-exam#count" to false, "numbers/sum" to true), end.results)
        assertEquals("both right answers count as solved", 2, end.solved)
        assertEquals(1, end.rightAtFirstTry)
    }

    @Test
    fun `an exercise is asked again only once`() {
        val twice = session("first-exam#count").answer(rightly = false).next().answer(rightly = false)
        assertEquals(2, twice.queue.size)
        assertTrue(twice.isComplete)
        assertEquals(0, twice.solved)
    }

    @Test
    fun `a mistake in the last exercise keeps the session open`() {
        val missed = session("numbers/sum", "first-exam#count").answer().next().answer(rightly = false)
        assertFalse(missed.isLastItem)
        assertFalse(missed.isComplete)
        assertEquals("first-exam#count", missed.next().onScreen)
    }

    @Test
    fun `an exercise of a lesson solved at the second try is a mistake that was solved`() {
        val wrong = session("stones/count").answer(rightly = false)
        assertTrue("nothing is settled while the exercise is open", wrong.results.isEmpty())

        val solved = wrong.act { answered(it.retry()) }
        assertEquals(mapOf("stones/count" to false), solved.results)
        assertEquals(1, solved.solved)
        assertEquals("it comes back at the end", 2, solved.queue.size)
    }

    @Test
    fun `an answer the app has shown is a mistake and does not count as solved`() {
        val shown = session("stones/weakest").act { it.showAnswer() }
        assertEquals(mapOf("stones/weakest" to false), shown.results)
        assertEquals(0, shown.solved)
    }

    @Test
    fun `what the learner does after an exercise is over changes nothing`() {
        val over = session("stones/weakest", "numbers/sum").act { it.showAnswer() }
        val tapped = over.act { answered(it) }
        assertEquals(over.results, tapped.results)
        assertEquals(over.solved, tapped.solved)
        assertEquals(over.queue, tapped.queue)
    }

    @Test
    fun `an action that changes nothing gives the same session back`() {
        val start = session("numbers/sum")
        assertSame(start, start.act { it })
        assertSame(start, start.act { it.skip() })
    }
}
