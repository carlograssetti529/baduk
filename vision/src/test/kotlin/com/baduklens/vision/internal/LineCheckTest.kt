package com.baduklens.vision.internal

import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineCheckTest {

    /** What is really on the board of the test pictures. */
    private val truth = listOf(
        "W........",
        ".........",
        "..WB.....",
        "..BW.....",
        ".........",
        ".....W...",
        ".........",
        ".........",
        "........W",
    )

    /** The same, but the reader also "saw" white stones at three empty points: in a corner, at an edge, in the middle. */
    private val withThreeFalseWhites = listOf(
        "W.......W",
        ".........",
        "..WB.....",
        "W.BW.....",
        ".........",
        ".....W...",
        "......W..",
        ".........",
        "........W",
    )
    private val falseWhites = setOf(Point(8, 0), Point(0, 3), Point(6, 6))

    @Test
    fun `the lines are plain to see at empty points and hidden under stones`() {
        val visibility = GridLines.visibility(TestPictures.flatBoard(truth))

        val expected = (TestPictures.WOOD - TestPictures.DARK_LINE).toDouble() / TestPictures.WOOD
        assertEquals("an empty point in the middle", expected, visibility[4][4], 0.01)
        assertEquals("an empty corner has only two arms", expected, visibility[8][0], 0.01)
        assertEquals("a white stone", 0.0, visibility[2][2], 0.01)
        assertEquals("a black stone", 0.0, visibility[2][3], 0.01)
        assertEquals("a white stone in a corner", 0.0, visibility[0][0], 0.01)
    }

    @Test
    fun `real white stones are kept`() {
        assertEquals(emptySet<Point>(), LineCheck.falseWhites(TestPictures.flatBoard(truth), reading(truth)))
    }

    @Test
    fun `a white stone that the lines show through is found, also at the edge and in a corner`() {
        val found = LineCheck.falseWhites(TestPictures.flatBoard(truth), reading(withThreeFalseWhites))

        assertEquals(falseWhites, found)
    }

    @Test
    fun `a stone that lies beside its point is kept - it still hides the line on one side`() {
        val shifted = TestPictures.flatBoard(truth, stoneShift = 8)

        assertEquals(emptySet<Point>(), LineCheck.falseWhites(shifted, reading(truth)))
    }

    @Test
    fun `faint lines prove nothing`() {
        val faint = TestPictures.flatBoard(truth, line = TestPictures.WOOD - 3)

        assertEquals(emptySet<Point>(), LineCheck.falseWhites(faint, reading(withThreeFalseWhites)))
    }

    @Test
    fun `a reading without empty points gives nothing to compare with`() {
        val full = List(9) { "W".repeat(9) }

        assertTrue(LineCheck.falseWhites(TestPictures.flatBoard(truth), reading(full)).isEmpty())
    }
}
