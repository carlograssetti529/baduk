package com.baduklens.vision.internal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * The grid repair on a real picture: a photo of a computer screen that shows a 19 x 19 diagram
 * (vision/testdata/screen0001.bgr.raw - 800 x 774 pixels, coloured stripes from the screen, turned a little).
 *
 * The recogniser finds the grid in the picture as it is. But after the same picture was saved as a
 * JPEG, made brighter, or given a dark margin, it answered with the grids below - each more than a
 * line off somewhere, so that dozens of stones were read at wrong points. [GridRepair] must bring
 * every one of them back.
 */
class ScreenPhotoGridTest {

    private val photo = BgrImage(File("testdata/screen0001.bgr.raw").readBytes(), width = 800, height = 774, Placement(1f))

    /** The grid as it really lies in the picture: x0, y0, ... x3, y3. */
    private val right = listOf(48.1, 19.0, 744.0, 65.3, 706.7, 733.3, 25.3, 723.6)

    /** The distance between two neighbouring lines of that grid, in pixels. */
    private val cell = 38.7

    private fun cellsApart(a: List<Double>, b: List<Double>): Double = a.indices.maxOf { abs(a[it] - b[it]) } / cell

    @Test
    fun `grids the recogniser got wrong on this photo are moved onto the lines`() {
        val wrongGrids = mapOf(
            "after saving as JPEG" to listOf(25.8, 20.5, 749.5, 66.9, 751.6, 737.7, 33.3, 726.6),
            "after brightening" to listOf(28.0, 20.5, 749.0, 67.7, 752.8, 738.2, 33.2, 727.6),
            "with a dark margin (one line off to the left and down)" to listOf(8.8, 59.0, 705.0, 101.0, 669.2, 769.9, -15.4, 760.6),
        )

        for ((what, grid) in wrongGrids) {
            val decision = GridRepair.check(photo, grid, boardSize = 19)

            assertTrue(what, decision.wasRepaired)
            val apart = cellsApart(decision.corners, right)
            assertTrue("$what: ends $apart cells from the right grid", apart < 0.15)
        }
    }

    @Test
    fun `the right grid stays as it is`() {
        val decision = GridRepair.check(photo, right, boardSize = 19)

        assertFalse(decision.wasRepaired)
        assertEquals(right, decision.corners)
    }
}
