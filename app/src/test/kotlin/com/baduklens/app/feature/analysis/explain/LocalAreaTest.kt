package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.ui.board.VariationStone
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAreaTest {

    private val empty = Board.empty(19)

    @Test
    fun `the surroundings of a move are cut off at the edge of the board`() {
        assertEquals(9 * 9, LocalArea.around(Point(9, 9), boardSize = 19).size)
        assertEquals(5 * 5, LocalArea.around(Point(0, 0), boardSize = 19).size)
        assertTrue(Point(4, 4) in LocalArea.around(Point(0, 0), boardSize = 19))
        assertEquals("a diagonal step counts as one line", 3, LocalArea.distance(Point(2, 2), Point(5, 4)))
    }

    @Test
    fun `the stones of a line are numbered and take turns`() {
        val stones = LocalArea.startOf(listOf(Point(3, 3), Point(4, 3), Point(3, 4)), first = Stone.WHITE, board = empty)

        assertEquals(
            listOf(
                VariationStone(Point(3, 3), Stone.WHITE, number = 1),
                VariationStone(Point(4, 3), Stone.BLACK, number = 2),
                VariationStone(Point(3, 4), Stone.WHITE, number = 3),
            ),
            stones,
        )
    }

    @Test
    fun `the line ends at a pass and when the play moves elsewhere`() {
        fun shown(vararg line: Point?) = LocalArea.startOf(line.toList(), Stone.BLACK, empty).map { it.number }

        assertEquals(listOf(1, 2), shown(Point(3, 3), Point(4, 3), null, Point(4, 4)))
        assertEquals(listOf(1), shown(Point(3, 3), Point(15, 15), Point(4, 4)))
        assertEquals("each stone may be four lines from any stone before it", listOf(1, 2, 3), shown(Point(3, 3), Point(7, 3), Point(11, 3)))
        assertTrue(shown(null, Point(3, 3)).isEmpty())
    }

    @Test
    fun `the line ends at a point that is in use`() {
        val board = Board.fromRows(listOf("....", ".W..", "....", "...."))
        fun shown(vararg line: Point) = LocalArea.startOf(line.toList(), Stone.BLACK, board).map { it.number }

        assertEquals("a stone stood there and was captured in the line", listOf(1), shown(Point(0, 0), Point(1, 1)))
        assertEquals("a point of the line itself", listOf(1, 2), shown(Point(0, 0), Point(2, 2), Point(0, 0)))
    }

    @Test
    fun `a picture shows eight stones at most`() {
        val line = List(12) { Point(it, 0) }

        assertEquals(8, LocalArea.startOf(line, Stone.BLACK, empty).size)
    }
}
