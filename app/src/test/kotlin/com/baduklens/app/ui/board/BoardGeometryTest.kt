package com.baduklens.app.ui.board

import androidx.compose.ui.geometry.Offset
import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardGeometryTest {

    private val geometry = BoardGeometry(boardSize = 19, side = 1000f, showCoordinates = true)

    @Test
    fun `the grid sits in the middle of the drawing area`() {
        assertEquals(1000f, geometry.x(0) + geometry.x(18), 0.01f)
        assertEquals(geometry.cell, geometry.x(1) - geometry.x(0), 0.001f)
        assertEquals(Offset(geometry.x(3), geometry.y(15)), geometry.centre(Point(3, 15)))
    }

    @Test
    fun `without coordinates the grid is larger`() {
        val plain = BoardGeometry(boardSize = 19, side = 1000f, showCoordinates = false)
        assertTrue(plain.cell > geometry.cell)
        assertTrue("a stone on the edge still fits", plain.margin > plain.stoneRadius)
    }

    @Test
    fun `a touch finds the nearest point`() {
        val centre = geometry.centre(Point(4, 7))
        val nudge = geometry.cell * 0.45f

        assertEquals(Point(4, 7), geometry.pointAt(centre.x, centre.y))
        assertEquals(Point(4, 7), geometry.pointAt(centre.x + nudge, centre.y - nudge))
        assertEquals(Point(5, 7), geometry.pointAt(centre.x + geometry.cell * 0.55f, centre.y))
    }

    @Test
    fun `a touch just outside the outer line still counts, further out does not`() {
        val corner = geometry.centre(Point(0, 0))

        assertEquals(Point(0, 0), geometry.pointAt(corner.x - geometry.cell * 0.4f, corner.y - geometry.cell * 0.4f))
        assertNull(geometry.pointAt(corner.x - geometry.cell * 0.6f, corner.y))
        assertNull(geometry.pointAt(999f, 500f))
    }

    @Test
    fun `star points are where players expect them`() {
        assertEquals(9, StarPoints.of(19).size)
        assertTrue(StarPoints.of(19).containsAll(listOf(Point(3, 3), Point(9, 9), Point(15, 15), Point(9, 3))))
        assertEquals(setOf(Point(3, 3), Point(9, 3), Point(6, 6), Point(3, 9), Point(9, 9)), StarPoints.of(13).toSet())
        assertEquals(setOf(Point(2, 2), Point(6, 2), Point(4, 4), Point(2, 6), Point(6, 6)), StarPoints.of(9).toSet())
        assertTrue(StarPoints.of(5).isEmpty())
    }
}
