package com.baduklens.core.rules

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.positionOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoRulesIllegalMoveTest {

    private val rejected = { reason: IllegalMove -> MoveOutcome.Rejected(reason) }

    @Test
    fun `a move outside the board is rejected`() {
        val position = positionOf(Stone.BLACK, "..", "..")

        assertEquals(rejected(IllegalMove.OFF_BOARD), GoRules.play(position, Point(2, 0)))
        assertEquals(rejected(IllegalMove.OFF_BOARD), GoRules.play(position, Point(0, -1)))
    }

    @Test
    fun `a move on a stone is rejected`() {
        val position = positionOf(Stone.BLACK, "W.", "..")

        assertEquals(rejected(IllegalMove.OCCUPIED), GoRules.play(position, Point(0, 0)))
    }

    @Test
    fun `a single stone may not be played where it has no liberties`() {
        val position = positionOf(
            Stone.BLACK,
            ".W...",
            "W.W..",
            ".W...",
            ".....",
            ".....",
        )
        assertEquals(rejected(IllegalMove.SUICIDE), GoRules.play(position, Point(1, 1)))
        assertFalse(GoRules.isLegal(position, Point(1, 1)))
    }

    @Test
    fun `a move that leaves its whole group without liberties is rejected`() {
        val position = positionOf(
            Stone.BLACK,
            "BW...",
            ".W...",
            "W....",
            ".....",
            ".....",
        )
        assertEquals(rejected(IllegalMove.SUICIDE), GoRules.play(position, Point(0, 1)))
    }

    // The ko used below. Black takes the white stone at (1, 1) by playing (2, 1):
    //     . B W . .
    //     B W . W .
    //     . B W . .
    private val beforeKo = positionOf(
        Stone.BLACK,
        ".BW..",
        "BW.W.",
        ".BW..",
        ".....",
        ".....",
    )

    @Test
    fun `taking a ko forbids the immediate recapture`() {
        val taken = GoRules.play(beforeKo, Point(2, 1)) as MoveOutcome.Played

        assertEquals(listOf(Point(1, 1)), taken.captured)
        assertEquals(Point(1, 1), taken.position.koPoint)
        assertEquals(rejected(IllegalMove.KO), GoRules.play(taken.position, Point(1, 1)))
        assertFalse(GoRules.isLegal(taken.position, Point(1, 1)))
    }

    @Test
    fun `the ko may be retaken after a move elsewhere`() {
        val taken = (GoRules.play(beforeKo, Point(2, 1)) as MoveOutcome.Played).position
        val whiteElsewhere = (GoRules.play(taken, Point(4, 4)) as MoveOutcome.Played).position
        assertNull(whiteElsewhere.koPoint)
        val blackElsewhere = (GoRules.play(whiteElsewhere, Point(0, 4)) as MoveOutcome.Played).position

        val retaken = GoRules.play(blackElsewhere, Point(1, 1)) as MoveOutcome.Played

        assertEquals(listOf(Point(2, 1)), retaken.captured)
        assertEquals("now Black may not retake at once", Point(2, 1), retaken.position.koPoint)
    }

    @Test
    fun `a snapback is not a ko`() {
        // Black takes the white stone at (2, 0) by playing (1, 0). His two stones are then in atari,
        // and White may take both back at once - that is a snapback, not a ko.
        val position = positionOf(
            Stone.BLACK,
            "B.WB.",
            "WWB..",
            ".....",
            ".....",
            ".....",
        )
        val taken = GoRules.play(position, Point(1, 0)) as MoveOutcome.Played
        assertEquals(listOf(Point(2, 0)), taken.captured)
        assertNull(taken.position.koPoint)

        val snapback = GoRules.play(taken.position, Point(2, 0))

        assertTrue(snapback is MoveOutcome.Played)
        assertEquals(setOf(Point(0, 0), Point(1, 0)), (snapback as MoveOutcome.Played).captured.toSet())
    }
}
