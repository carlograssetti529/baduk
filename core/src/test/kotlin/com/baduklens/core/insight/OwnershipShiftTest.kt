package com.baduklens.core.insight

import com.baduklens.core.boardOf
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnershipShiftTest {

    private val board = boardOf("BW.", "...", "...")

    /** A forecast that is 0 (undecided) everywhere except at the given points. */
    private fun forecast(vararg values: Pair<Point, Float>): List<Float> =
        MutableList(9) { 0f }.also { list -> values.forEach { (point, value) -> list[point.y * 3 + point.x] = value } }

    private val blackStone = Point(0, 0)
    private val whiteStone = Point(1, 0)
    private val empty = Point(2, 2)

    @Test
    fun `stones and points that clearly change hands are sorted by what is on them`() {
        val first = forecast(blackStone to 0.9f, whiteStone to 0.8f, empty to 0.7f)
        val otherwise = forecast(blackStone to -0.6f, whiteStone to -0.9f, empty to 0.0f)

        val shift = OwnershipShifts.between(board, Stone.BLACK, first, otherwise)!!

        assertEquals(listOf(blackStone), shift.saved)
        assertEquals(listOf(whiteStone), shift.killed)
        assertEquals(listOf(empty), shift.gained)
        assertEquals(3, shift.points.size)
    }

    @Test
    fun `for White the forecasts are read the other way round`() {
        val first = forecast(blackStone to -0.9f, whiteStone to -0.8f)
        val otherwise = forecast(blackStone to 0.5f, whiteStone to 0.5f)

        val shift = OwnershipShifts.between(board, Stone.WHITE, first, otherwise)!!

        assertEquals(listOf(whiteStone), shift.saved)
        assertEquals(listOf(blackStone), shift.killed)
    }

    @Test
    fun `points that are the player's either way, or not expected to be the player's, are left out`() {
        val first = forecast(blackStone to 0.9f, whiteStone to 0.4f, empty to -0.2f)
        val otherwise = forecast(blackStone to 0.4f, whiteStone to -0.9f, empty to -1.0f)

        val shift = OwnershipShifts.between(board, Stone.BLACK, first, otherwise)!!

        assertTrue("likely the player's either way", shift.saved.isEmpty())
        assertTrue("0.4 is not yet expected", shift.killed.isEmpty())
        assertTrue("better than before, but still the opponent's", shift.gained.isEmpty())
    }

    @Test
    fun `only the change that hangs together with the surroundings of a point is kept`() {
        val shift = OwnershipShift(
            saved = listOf(Point(0, 0), Point(1, 0), Point(2, 0), Point(3, 0)), // a chain that starts near the centre
            killed = listOf(Point(9, 9)),                                         // far away, alone
            gained = listOf(Point(3, 1), Point(8, 0)),                            // one touches the chain, one does not
        )

        val near = shift.around(centre = Point(0, 1), reach = 1)

        assertEquals("the whole chain, although it runs out of reach", shift.saved, near.saved)
        assertTrue(near.killed.isEmpty())
        assertEquals(listOf(Point(3, 1)), near.gained)
    }

    @Test
    fun `forecasts for another board size are refused`() {
        assertNull(OwnershipShifts.between(board, Stone.BLACK, List(9) { 0f }, List(8) { 0f }))
        assertNull(OwnershipShifts.between(board, Stone.BLACK, List(361) { 0f }, List(9) { 0f }))
    }
}
