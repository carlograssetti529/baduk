package com.baduklens.core.course

import com.baduklens.core.course.CourseFixtures.at
import com.baduklens.core.model.Stone
import com.baduklens.core.rules.IllegalMove
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class PlayProgressTest {

    private fun start(stepId: String) = PlayProgress.start(CourseFixtures.playStep(stepId))

    @Test
    fun `a problem starts with its position and knows a right move`() {
        val start = start("capture")
        assertEquals(PlayOutcome.SOLVING, start.outcome)
        assertEquals(Stone.WHITE, start.position.board[at("E5")])
        assertEquals(at("E4"), start.rightMove)
    }

    @Test
    fun `the right move of a one-move problem solves it`() {
        val solved = start("capture").play(at("E4"))
        assertEquals(PlayOutcome.SOLVED, solved.outcome)
        assertNull(solved.position.board[at("E5")]) // the stone is off the board
        assertEquals(at("E4"), solved.lastMove)
        assertNull(solved.beforeReply)
        assertNull(solved.rightMove)
    }

    @Test
    fun `the lesson replies to a right move, and the problem goes on`() {
        val afterReply = start("chase").play(at("C2"))
        assertEquals(PlayOutcome.SOLVING, afterReply.outcome)
        assertEquals(Stone.WHITE, afterReply.position.board[at("D1")])
        assertEquals(at("D1"), afterReply.lastMove)
        // The position in between is kept, so that the screen can show the learner's stone before the reply.
        assertNull(afterReply.beforeReply!!.board[at("D1")])
        assertEquals(at("E1"), afterReply.rightMove)

        val solved = afterReply.play(at("E1"))
        assertEquals(PlayOutcome.SOLVED, solved.outcome)
        assertNull(solved.position.board[at("C1")])
        assertNull(solved.position.board[at("D1")])
    }

    @Test
    fun `a known mistake is answered and named`() {
        val wrong = start("chase").play(at("D1"))
        assertEquals(PlayOutcome.WRONG, wrong.outcome)
        assertEquals("d1", wrong.wrongName)
        assertEquals(Stone.WHITE, wrong.position.board[at("C2")]) // White gets out
        assertNotNull(wrong.beforeReply)
    }

    @Test
    fun `a move the lesson does not know is a mistake without a name`() {
        val wrong = start("chase").play(at("H8"))
        assertEquals(PlayOutcome.WRONG, wrong.outcome)
        assertNull(wrong.wrongName)
        assertEquals(Stone.BLACK, wrong.position.board[at("H8")])

        val later = start("chase").play(at("C2")).play(at("H8")) // right first, then astray
        assertEquals(PlayOutcome.WRONG, later.outcome)
        assertEquals("late", start("chase").play(at("C2")).play(at("B2")).wrongName)
    }

    @Test
    fun `with a goal every move that reaches it is right`() {
        assertEquals(PlayOutcome.SOLVED, start("either").play(at("C7")).outcome)
        assertEquals(PlayOutcome.SOLVED, start("either").play(at("J7")).outcome)
        assertEquals(PlayOutcome.WRONG, start("either").play(at("E5")).outcome)
    }

    @Test
    fun `with a goal alone, the answer to show is a move that reaches it`() {
        assertEquals(at("C7"), start("either").rightMove) // the first such point, row by row from the top
    }

    @Test
    fun `a move against the rules is not played`() {
        val start = start("capture")
        val tried = start.play(at("E5")) // there is a stone
        assertEquals(IllegalMove.OCCUPIED, tried.notAllowed)
        assertEquals(PlayOutcome.SOLVING, tried.outcome)
        assertEquals(start.position, tried.position)
        assertNull(tried.play(at("E4")).notAllowed) // the note goes away with the next move
    }

    @Test
    fun `nothing can be played once the problem is over`() {
        val solved = start("capture").play(at("E4"))
        assertSame(solved, solved.play(at("A1")))
    }
}
