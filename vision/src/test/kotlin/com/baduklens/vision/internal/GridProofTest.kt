package com.baduklens.vision.internal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [GridProof] and the counting behind it ([SeenLines]), on painted photos ([TestPictures.photo]). */
class GridProofTest {

    /** A grid seen a little from the side, with room for more lines around it. */
    private val corners = doubleArrayOf(110.0, 100.0, 650.0, 112.0, 642.0, 646.0, 102.0, 636.0)

    private fun photoOf(boardSize: Int) = TestPictures.photo(width = 760, height = 750, corners = corners, boardSize = boardSize)

    /** The corners of the lines [first] to [last] of the painted board of [boardSize] lines. */
    private fun part(boardSize: Int, first: Double, last: Double): List<Double> =
        GridShape(corners, boardSize).cornersOfPart(first, first, last, last)!!.toList()

    @Test
    fun `a grid that lies on all the lines of the board is proven`() {
        for (boardSize in listOf(9, 13, 19)) {
            assertTrue("$boardSize x $boardSize", GridProof.holds(photoOf(boardSize), corners.toList(), boardSize))
        }
    }

    @Test
    fun `a grid over every second line of the board is not proven`() {
        // 19 lines laid over a board of 37: between any two of them the picture has one more line
        assertFalse(GridProof.holds(photoOf(37), corners.toList(), boardSize = 19))
        // 9 lines laid over the lines 1, 3, ... 17 of a 19 x 19 board
        assertFalse(GridProof.holds(photoOf(19), part(19, first = 1.0, last = 17.0), boardSize = 9))
    }

    @Test
    fun `a small grid whose lines go on outside it is not proven`() {
        assertFalse(GridProof.holds(photoOf(13), part(13, first = 2.0, last = 10.0), boardSize = 9))
        assertFalse(GridProof.holds(photoOf(19), part(19, first = 3.0, last = 15.0), boardSize = 13))
    }

    @Test
    fun `a grid of 19 lines is proven although a line is seen outside it`() {
        // In real pictures that line is the dark edge of the photo itself. There is no bigger board it could belong to.
        assertTrue(GridProof.holds(photoOf(21), part(21, first = 1.0, last = 19.0), boardSize = 19))
    }

    @Test
    fun `a grid beside the lines, on bare wood or reaching out of the picture is not proven`() {
        val halfACellBeside = corners.map { it + 15.0 }
        val bareWood = BgrImage(ByteArray(760 * 750 * BgrPixels.BYTES_PER_PIXEL) { TestPictures.WOOD.toByte() }, 760, 750, Placement(1f))
        // the same board in a picture that ends before the board's right side does
        val cutOff = TestPictures.photo(width = 640, height = 750, corners = corners, boardSize = 19)

        assertFalse(GridProof.holds(photoOf(19), halfACellBeside, boardSize = 19))
        assertFalse(GridProof.holds(bareWood, corners.toList(), boardSize = 19))
        assertFalse(GridProof.holds(cutOff, corners.toList(), boardSize = 19))
    }

    @Test
    fun `lines are counted on the grid, between its lines and next to it`() {
        val picture = GreyPicture.blurredFrom(photoOf(13))
        val whole = corners
        val middle = part(13, first = 2.0, last = 10.0).toDoubleArray()
        val seen = SeenLines(picture, SeenLines.clearPieceOf(LineFit(picture, boardSize = 13).lines(whole)))

        assertEquals(26, seen.count(whole, boardSize = 13))
        assertEquals(0, seen.countBetween(whole, boardSize = 13))
        assertEquals(0, seen.countNextTo(whole, boardSize = 13))
        assertEquals(18, seen.count(middle, boardSize = 9))
        assertEquals(4, seen.countNextTo(middle, boardSize = 9))
        // 7 lines over the lines 0, 2, ... 12: six rows and six columns of the board lie between them
        assertEquals(12, seen.countBetween(whole, boardSize = 7))
    }

    @Test
    fun `a line is seen if a quarter of it shows`() {
        val seen = SeenLines(GreyPicture.blurredFrom(photoOf(9)), clearLine = 40.0)
        fun line(dark: Int) = DoubleArray(24) { if (it < dark) 30.0 else 2.0 }

        assertTrue("stones hide most of it", seen.isSeen(line(dark = 6)))
        assertFalse(seen.isSeen(line(dark = 5)))
        assertFalse("a faint shadow is no line", seen.isSeen(DoubleArray(24) { 10.0 }))
    }
}
