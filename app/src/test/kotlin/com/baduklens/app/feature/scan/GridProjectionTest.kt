package com.baduklens.app.feature.scan

import com.baduklens.vision.BoardCorners
import com.baduklens.vision.ImagePoint
import org.junit.Assert.assertEquals
import org.junit.Test

class GridProjectionTest {

    private fun assertPoint(expectedX: Float, expectedY: Float, actual: ImagePoint) {
        assertEquals(expectedX, actual.x, 0.01f)
        assertEquals(expectedY, actual.y, 0.01f)
    }

    @Test
    fun `a board seen from straight above is an even grid`() {
        val grid = GridProjection(BoardCorners(ImagePoint(100f, 50f), ImagePoint(500f, 50f), ImagePoint(500f, 450f), ImagePoint(100f, 450f)))

        assertPoint(100f, 50f, grid.gridPoint(0, 0, 9))
        assertPoint(500f, 450f, grid.gridPoint(8, 8, 9))
        assertPoint(300f, 250f, grid.gridPoint(4, 4, 9))
        assertPoint(150f, 50f, grid.gridPoint(1, 0, 9))
    }

    @Test
    fun `every corner of a tilted board lands on its corner point`() {
        val corners = BoardCorners(ImagePoint(222f, 354f), ImagePoint(750f, 356f), ImagePoint(775f, 895f), ImagePoint(155f, 890f))
        val grid = GridProjection(corners)

        assertPoint(222f, 354f, grid.at(0f, 0f))
        assertPoint(750f, 356f, grid.at(1f, 0f))
        assertPoint(775f, 895f, grid.at(1f, 1f))
        assertPoint(155f, 890f, grid.at(0f, 1f))
    }

    @Test
    fun `the middle of a tilted board is where its diagonals cross`() {
        // A trapezoid: the far edge (top) is half as wide as the near edge.
        val grid = GridProjection(BoardCorners(ImagePoint(100f, 0f), ImagePoint(200f, 0f), ImagePoint(300f, 300f), ImagePoint(0f, 300f)))

        // The diagonals (100,0)-(300,300) and (200,0)-(0,300) cross at (150, 75): a quarter of the way
        // down, so nearer the far edge.
        assertPoint(150f, 75f, grid.at(0.5f, 0.5f))
    }

    @Test
    fun `collapsed corners do not crash`() {
        val point = ImagePoint(10f, 10f)
        val grid = GridProjection(BoardCorners(point, point, point, point))
        assertPoint(10f, 10f, grid.at(0.5f, 0.5f))
    }
}
