package com.baduklens.app.ui.board

import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardViewportTest {

    /** The top-right corner of the large board, nine lines wide, in a picture of 900 pixels. */
    private val window = BoardWindow(left = 10, top = 0, lines = 9)
    private val corner = BoardViewport(boardSize = 19, side = 900f, showCoordinates = true, window = window)

    @Test
    fun `without a window the whole board fills the picture`() {
        val whole = BoardViewport(boardSize = 19, side = 900f, showCoordinates = true, window = null)
        assertTrue(whole.showCoordinates)
        assertEquals(900f, whole.geometry.side, 0.01f)
        assertEquals(0f, whole.left, 0f)
        assertEquals(0f, whole.top, 0f)

        val centre = whole.geometry.centre(Point(3, 15))
        assertEquals(Point(3, 15), whole.pointAt(centre.x, centre.y))
        assertNull("outside the grid", whole.pointAt(-200f, 450f))
    }

    @Test
    fun `a window is drawn as large as a small board of its size`() {
        val nine = BoardGeometry(boardSize = 9, side = 900f, showCoordinates = false)
        assertEquals(nine.cell, corner.geometry.cell, 0.001f)
        assertFalse("a part of the board has no letters and numbers around it", corner.showCoordinates)
        assertEquals(10 * nine.cell, corner.left, 0.01f)
        assertEquals(0f, corner.top, 0f)
    }

    @Test
    fun `the corners of the window are in the corners of the picture`() {
        val geometry = corner.geometry
        val topLeft = geometry.centre(Point(10, 0))
        val bottomRight = geometry.centre(Point(18, 8))
        assertEquals(geometry.margin, topLeft.x - corner.left, 0.01f)
        assertEquals(geometry.margin, topLeft.y - corner.top, 0.01f)
        assertEquals(900f - geometry.margin, bottomRight.x - corner.left, 0.01f)
        assertEquals(900f - geometry.margin, bottomRight.y - corner.top, 0.01f)
    }

    @Test
    fun `a touch on the picture finds the point of the large board`() {
        val cell = corner.geometry.cell
        val margin = corner.geometry.margin
        assertEquals(Point(10, 0), corner.pointAt(margin, margin))
        assertEquals(Point(18, 8), corner.pointAt(900f - margin, 900f - margin))
        assertEquals(Point(14, 4), corner.pointAt(450f, 450f))
        assertEquals("a touch near a point means that point", Point(15, 3), corner.pointAt(450f + cell * 1.3f, 450f - cell * 0.8f))
    }

    @Test
    fun `a touch on what lies outside the window is no answer`() {
        val cell = corner.geometry.cell
        // The left edge of the picture is nearer to column 9 than to column 10, and column 9 is not shown.
        assertNull(corner.pointAt(cell * 0.1f, 450f))
        // Below the window the board goes on, but the picture ends there.
        assertNull(corner.pointAt(450f, 900f - cell * 0.1f))
    }
}
