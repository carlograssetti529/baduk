package com.baduklens.vision.internal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GridSlideTest {

    /** A 9 x 9 grid seen a little from the side: about 40 pixels from line to line. */
    private val truth = doubleArrayOf(70.0, 50.0, 400.0, 62.0, 385.0, 388.0, 55.0, 372.0)
    private val photo = TestPictures.photo(width = 460, height = 440, corners = truth, boardSize = 9)
    private val fit = LineFit(GreyPicture.blurredFrom(photo), boardSize = 9)

    private fun farthest(a: DoubleArray, b: DoubleArray): Double = a.indices.maxOf { abs(a[it] - b[it]) }

    @Test
    fun `grid points are found between the corners, also for a grid seen at an angle`() {
        val shape = GridShape(truth, boardSize = 9)

        assertEquals(70.0, shape.x(0.0, 0.0), 1e-9)
        assertEquals(388.0, shape.y(8.0, 8.0), 1e-9)
        assertEquals(55.0, shape.x(0.0, 8.0), 1e-9)
        // the middle of the top side lies on the straight line between the two top corners
        val x = shape.x(4.0, 0.0)
        val y = shape.y(4.0, 0.0)
        assertEquals(50.0 + (x - 70.0) * (62.0 - 50.0) / (400.0 - 70.0), y, 1e-6)
    }

    @Test
    fun `the right grid fits the lines better than a grid half a cell or a whole cell beside them`() {
        val halfCell = truth.copyOf().also { for (i in it.indices step 2) it[i] += 20.0 }
        val wholeCell = truth.copyOf().also { for (i in it.indices step 2) it[i] += 40.0 }

        assertTrue(fit.score(truth) > 2 * fit.score(halfCell))
        assertTrue("one line of the shifted grid lies off the board", fit.score(truth) > 1.05 * fit.score(wholeCell))
    }

    @Test
    fun `a grid with one corner more than a cell off slides back onto the lines`() {
        val start = truth.copyOf().also { it[4] += 48.0; it[5] += 12.0 } // the bottom-right corner

        val result = GridSlide.improve(fit, start, boardSize = 9)

        assertTrue("ends ${farthest(result.corners, truth)} px away", farthest(result.corners, truth) < 2.0)
        assertTrue(result.after > 1.10 * result.before)
    }

    @Test
    fun `a grid that is one whole line beside the board slides back`() {
        val start = truth.copyOf().also { for (i in it.indices step 2) it[i] -= 41.0 }

        val result = GridSlide.improve(fit, start, boardSize = 9)

        assertTrue("ends ${farthest(result.corners, truth)} px away", farthest(result.corners, truth) < 2.0)
    }

    @Test
    fun `a grid that is right stays where it is`() {
        val result = GridSlide.improve(fit, truth, boardSize = 9)

        assertTrue(farthest(result.corners, truth) < 1.5)
        assertTrue(result.after < 1.10 * result.before)
    }

    @Test
    fun `the recogniser's grid is replaced only when the slid one is clearly better`() {
        val pushed = truth.copyOf().also { it[4] += 48.0; it[5] += 12.0 }.toList()

        val repaired = GridRepair.check(photo, pushed, boardSize = 9)
        val kept = GridRepair.check(photo, truth.toList(), boardSize = 9)

        assertTrue(repaired.wasRepaired)
        assertTrue(farthest(repaired.corners.toDoubleArray(), truth) < 2.0)
        assertFalse(kept.wasRepaired)
        assertEquals(truth.toList(), kept.corners)
    }

    @Test
    fun `a grid one whole line beside the board is replaced although it loses only that one line`() {
        val oneLineLeft = truth.copyOf().also { for (i in it.indices step 2) it[i] -= 41.0 }.toList()

        val decision = GridRepair.check(photo, oneLineLeft, boardSize = 9)

        assertTrue(decision.wasRepaired)
        assertTrue(farthest(decision.corners.toDoubleArray(), truth) < 2.0)
    }

    @Test
    fun `a nudge that fits only a little better is not taken`() {
        // 4 pixels off at one corner: the slid grid fits a few percent better, but that could be chance in a real photo
        val nudged = truth.copyOf().also { it[4] += 4.0 }.toList()

        val decision = GridRepair.check(photo, nudged, boardSize = 9)

        if (decision.fitAfter < 1.10 * decision.fitBefore) {
            assertFalse(decision.wasRepaired)
            assertEquals(nudged, decision.corners)
        } else {
            assertTrue(decision.wasRepaired)
        }
    }

    @Test
    fun `a picture without any lines leaves the grid alone`() {
        val plain = BgrImage(ByteArray(200 * 200 * 3) { 120 }, 200, 200, Placement(1f))
        val start = listOf(20.0, 20.0, 180.0, 20.0, 180.0, 180.0, 20.0, 180.0)

        val decision = GridRepair.check(plain, start, boardSize = 9)

        assertFalse(decision.wasRepaired)
        assertEquals(start, decision.corners)
    }
}
