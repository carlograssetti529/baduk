package com.baduklens.app.feature.analysis

import com.baduklens.app.ui.board.VariationStone
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Test

class CapturedStonesTest {

    /** Two white stones in the top-left corner with one liberty left, at the top-right of them. */
    private val board = Board.fromRows(
        listOf(
            "WW...",
            "BB...",
            ".....",
            ".....",
            ".....",
        ),
    )

    @Test
    fun `stones that the first move captures are found`() {
        val line = listOf(VariationStone(Point(2, 0), Stone.BLACK, number = 1))

        assertEquals(setOf(Point(0, 0), Point(1, 0)), CapturedStones.during(line, board))
    }

    @Test
    fun `a line that captures nothing leaves all stones`() {
        val line = listOf(
            VariationStone(Point(3, 3), Stone.BLACK, number = 1),
            VariationStone(Point(2, 0), Stone.WHITE, number = 2),
        )

        assertEquals(emptySet<Point>(), CapturedStones.during(line, board))
    }

    @Test
    fun `a numbered stone that is captured later stays in the picture`() {
        // White 1 at the top edge is captured by Black 2; only stones of the starting board count.
        val edge = Board.fromRows(listOf("B.B..", ".....", ".....", ".....", "....."))
        val line = listOf(
            VariationStone(Point(1, 0), Stone.WHITE, number = 1),
            VariationStone(Point(1, 1), Stone.BLACK, number = 2),
        )

        assertEquals(emptySet<Point>(), CapturedStones.during(line, edge))
    }

    @Test
    fun `the search stops at a move the rules do not allow`() {
        val line = listOf(
            VariationStone(Point(0, 1), Stone.WHITE, number = 1), // occupied: not a possible move
            VariationStone(Point(2, 0), Stone.BLACK, number = 2),
        )

        assertEquals(emptySet<Point>(), CapturedStones.during(line, board))
    }
}
