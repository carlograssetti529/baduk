package com.baduklens.app.ui.board

import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardWindowTest {

    @Test
    fun `a single point in the middle gets the smallest window around it`() {
        assertEquals(BoardWindow(left = 5, top = 5, lines = 9), BoardWindow.around(listOf(Point(9, 9)), boardSize = 19))
    }

    @Test
    fun `a point near a corner gets that corner of the board`() {
        assertEquals(BoardWindow(left = 10, top = 0, lines = 9), BoardWindow.around(listOf(Point(16, 3)), boardSize = 19))
    }

    @Test
    fun `a window that would stop just short of an edge is widened to show the edge`() {
        // A window of 9 lines around row 5 would start at row 1 and hide the first line.
        assertEquals(BoardWindow(left = 4, top = 0, lines = 10), BoardWindow.around(listOf(Point(9, 5)), boardSize = 19))
    }

    @Test
    fun `points far apart, a small board and no points at all show the whole board`() {
        assertEquals(BoardWindow.whole(19), BoardWindow.around(listOf(Point(2, 2), Point(16, 16)), boardSize = 19))
        assertEquals(BoardWindow.whole(9), BoardWindow.around(listOf(Point(4, 4)), boardSize = 9))
        assertEquals(BoardWindow.whole(19), BoardWindow.around(emptyList(), boardSize = 19))
    }

    @Test
    fun `every window shows all its points with room around them and never leaves the board`() {
        val groups = listOf(
            listOf(Point(0, 0)),
            listOf(Point(18, 18), Point(15, 16)),
            listOf(Point(3, 9), Point(7, 12), Point(5, 10)),
            listOf(Point(9, 0), Point(9, 6)),
            listOf(Point(12, 12), Point(6, 11)),
        )
        for (boardSize in listOf(13, 19)) {
            for (points in groups.map { group -> group.filter { it.x < boardSize && it.y < boardSize } }.filter { it.isNotEmpty() }) {
                val window = BoardWindow.around(points, boardSize)

                assertTrue("$window shows $points", points.all { it in window })
                assertTrue("$window is on the board", window.left >= 0 && window.top >= 0)
                assertTrue("$window is on the board", window.left + window.lines <= boardSize && window.top + window.lines <= boardSize)
                assertTrue("$window is not too small", window.lines >= BoardWindow.MIN_LINES)
            }
        }
    }
}
