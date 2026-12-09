package com.baduklens.core.rules

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.positionOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoRulesCaptureTest {

    private fun played(outcome: MoveOutcome): MoveOutcome.Played {
        assertTrue("expected the move to be played but got $outcome", outcome is MoveOutcome.Played)
        return outcome as MoveOutcome.Played
    }

    @Test
    fun `a stone without liberties is captured`() {
        val position = positionOf(
            Stone.BLACK,
            ".....",
            "..B..",
            ".BWB.",
            ".....",
            ".....",
        )
        val result = played(GoRules.play(position, Point(2, 3)))

        assertEquals(listOf(Point(2, 2)), result.captured)
        assertNull(result.position.board[2, 2])
        assertEquals(Stone.BLACK, result.position.board[2, 3])
        assertEquals(Stone.WHITE, result.position.toPlay)
        assertNull("four liberties after the capture: not a ko", result.position.koPoint)
    }

    @Test
    fun `a group of several stones is captured together`() {
        val position = positionOf(
            Stone.BLACK,
            ".BB..",
            "BWW..",
            ".BB..",
            ".....",
            ".....",
        )
        val result = played(GoRules.play(position, Point(3, 1)))

        assertEquals(setOf(Point(1, 1), Point(2, 1)), result.captured.toSet())
        assertTrue(result.position.board.points(Stone.WHITE).isEmpty())
    }

    @Test
    fun `a stone in the corner needs only two stones to be captured`() {
        val position = positionOf(
            Stone.BLACK,
            "WB...",
            ".....",
            ".....",
            ".....",
            ".....",
        )
        val result = played(GoRules.play(position, Point(0, 1)))

        assertEquals(listOf(Point(0, 0)), result.captured)
    }

    @Test
    fun `a stone on the edge needs three stones to be captured`() {
        val position = positionOf(
            Stone.BLACK,
            ".BWB.",
            ".....",
            ".....",
            ".....",
            ".....",
        )
        val result = played(GoRules.play(position, Point(2, 1)))

        assertEquals(listOf(Point(2, 0)), result.captured)
    }

    @Test
    fun `one move can capture two separate groups`() {
        val position = positionOf(
            Stone.BLACK,
            ".B.B.",
            "BW.WB",
            ".B.B.",
            ".....",
            ".....",
        )
        val result = played(GoRules.play(position, Point(2, 1)))

        assertEquals(setOf(Point(1, 1), Point(3, 1)), result.captured.toSet())
    }

    @Test
    fun `a move with no liberties is allowed when it captures`() {
        val position = positionOf(
            Stone.BLACK,
            ".WB..",
            "WB...",
            "B....",
            ".....",
            ".....",
        )
        val result = played(GoRules.play(position, Point(0, 0)))

        assertEquals(setOf(Point(1, 0), Point(0, 1)), result.captured.toSet())
        assertNull("two stones were taken: not a ko", result.position.koPoint)
    }

    @Test
    fun `a pass changes the player and nothing else`() {
        val position = positionOf(Stone.BLACK, "B.", ".W").copy(koPoint = Point(1, 0))
        val result = GoRules.pass(position)

        assertEquals(position.board, result.board)
        assertEquals(Stone.WHITE, result.toPlay)
        assertNull(result.koPoint)
    }
}
