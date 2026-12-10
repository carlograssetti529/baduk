package com.baduklens.vision.internal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * The photo of a screen from [ScreenPhotoGridTest], with a plain frame around it. With a bright frame
 * the recogniser gave up ("ambiguous board size") - the grids below are the ones it had at that moment.
 * The good ones must be laid onto the lines and proven ([GridRepair], [GridProof]), the bad ones
 * must not; and where no grid is of use, the frame must be cut away ([PlainMargin]).
 */
class ScreenPhotoMarginTest {

    private val photo = BgrImage(File("testdata/screen0001.bgr.raw").readBytes(), width = 800, height = 774, Placement(1f))

    /** The 19 x 19 grid as it really lies in the photo, and the distance between two of its lines in pixels. */
    private val right = listOf(48.1, 19.0, 744.0, 65.3, 706.7, 733.3, 25.3, 723.6)
    private val cell = 38.7

    /** How far [grid] is from the right grid, in cells, in the photo with a frame of [frame] pixels. */
    private fun cellsApart(grid: List<Double>, frame: Int): Double = grid.indices.maxOf { abs(grid[it] - right[it] - frame) } / cell

    @Test
    fun `the skewed 19 x 19 grid the recogniser gave up on is laid onto the lines and proven`() {
        val framed = TestPictures.framed(photo, pixels = 20, brightness = 200)
        val givenUp = listOf(18.75, 71.32, 713.94, 144.99, 733.27, 791.71, 18.67, 788.26) // up to 1.9 cells off

        val repaired = GridRepair.check(framed, givenUp, boardSize = 19)

        assertTrue(repaired.wasRepaired)
        assertTrue("ends ${cellsApart(repaired.corners, frame = 20)} cells from the right grid", cellsApart(repaired.corners, frame = 20) < 0.15)
        assertTrue(GridProof.holds(framed, repaired.corners, boardSize = 19))
    }

    @Test
    fun `a search that would stop one line below the board looks one line to each side and finds it`() {
        // The grid the recogniser gave up on with a frame of 3 pixels. Sliding it ends one line below the
        // board: every line but the last lies on a line there, and no step by a whole line lands on the
        // board, because the grid is also turned a little. A step by a line FOLLOWED by small steps does
        // ([GridSearch.takeBestLineBeside]) - without it this grid stayed 1.1 cells off, and was "proven".
        val framed = TestPictures.framed(photo, pixels = 3, brightness = 200)
        val givenUp = listOf(4.54, 71.38, 683.01, 125.75, 720.05, 774.65, 6.44, 772.28)

        val repaired = GridRepair.check(framed, givenUp, boardSize = 19)

        assertTrue(repaired.wasRepaired)
        assertTrue("ends ${cellsApart(repaired.corners, frame = 3)} cells from the right grid", cellsApart(repaired.corners, frame = 3) < 0.15)
        assertTrue(GridProof.holds(framed, repaired.corners, boardSize = 19))
    }

    @Test
    fun `the 9 x 9 grid the recogniser had with a brighter frame is not proven`() {
        val framed = TestPictures.framed(photo, pixels = 20, brightness = 235)
        val nineOverTheBoard = listOf(28.76, 182.33, 818.96, 182.11, 827.08, 787.04, 20.63, 786.82)

        val whole = GridGrow.check(framed, nineOverTheBoard, boardSize = 9)
        val repaired = GridRepair.check(framed, whole.corners, whole.boardSize)

        // Today it stays a 9 x 9 grid. Should GridGrow one day make the whole board of it, all the better.
        val isRightAfterAll = whole.boardSize == 19 && cellsApart(repaired.corners, frame = 20) < 0.15
        assertTrue(isRightAfterAll || !GridProof.holds(framed, repaired.corners, whole.boardSize))
    }

    @Test
    fun `the frame is cut away, two pixels into the photo`() {
        for (brightness in listOf(255, 235, 110)) {
            assertEquals("brightness $brightness", Area(22, 22, 818, 792), PlainMargin.inside(TestPictures.framed(photo, pixels = 20, brightness)))
            assertEquals("brightness $brightness, thinner than a cell", Area(4, 4, 800, 774), PlainMargin.inside(TestPictures.framed(photo, pixels = 2, brightness)))
        }
    }

    @Test
    fun `the photo itself has no plain margin`() {
        assertNull("its own edge is partly dark, partly wood", PlainMargin.inside(photo))
    }
}
