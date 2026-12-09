package com.baduklens.vision.internal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * [GridGrow]: a grid that is only a part of the board grows to the whole board; a real small board
 * stays small. The real picture is the photo of a screen from [ScreenPhotoGridTest] (19 x 19).
 */
class GridGrowTest {

    private val screen = BgrImage(File("testdata/screen0001.bgr.raw").readBytes(), width = 800, height = 774, Placement(1f))

    /** The 19 x 19 grid as it really lies in that picture, and the distance between two of its lines in pixels. */
    private val right = listOf(48.1, 19.0, 744.0, 65.3, 706.7, 733.3, 25.3, 723.6)
    private val cell = 38.7

    /** What the recogniser answered on the emulator after the picture was made 1.4 times brighter: 13 x 13, "ok". */
    private val thirteenOfIt = listOf(44.08, 16.39, 520.06, 50.97, 496.80, 504.54, 35.16, 492.42)

    private fun cellsApart(a: List<Double>, b: List<Double>): Double = a.indices.maxOf { abs(a[it] - b[it]) } / cell

    private fun brighter(image: BgrImage, times: Float): BgrImage {
        val bytes = ByteArray(image.bytes.size) { minOf(255f, (image.bytes[it].toInt() and 0xFF) * times).toInt().toByte() }
        return BgrImage(bytes, image.width, image.height, image.placement)
    }

    /** The grid as the app goes on with it: grown if need be, then laid onto the lines. */
    private fun grownAndRepaired(image: BgrImage, corners: List<Double>, boardSize: Int): Pair<Int, List<Double>> {
        val whole = GridGrow.check(image, corners, boardSize)
        return whole.boardSize to GridRepair.check(image, whole.corners, whole.boardSize).corners
    }

    @Test
    fun `13 x 13 lines of a 19 x 19 board grow to the whole board`() {
        for (photo in listOf(screen, brighter(screen, 1.4f))) {
            val whole = GridGrow.check(photo, thirteenOfIt, boardSize = 13)
            assertTrue(whole.wasGrown)

            val (size, corners) = grownAndRepaired(photo, thirteenOfIt, boardSize = 13)
            assertEquals(19, size)
            assertTrue("ends ${cellsApart(corners, right)} cells from the right grid", cellsApart(corners, right) < 0.15)
        }
    }

    @Test
    fun `9 x 9 lines from the middle of a 19 x 19 board grow to the whole board`() {
        val middle = GridShape(right.toDoubleArray(), boardSize = 19).cornersOfPart(left = 6.0, top = 4.0, right = 14.0, bottom = 12.0)!!

        val (size, corners) = grownAndRepaired(screen, middle.toList(), boardSize = 9)

        assertEquals(19, size)
        assertTrue("ends ${cellsApart(corners, right)} cells from the right grid", cellsApart(corners, right) < 0.15)
    }

    @Test
    fun `a real small board stays small, also with room for a bigger grid around it`() {
        for (boardSize in listOf(9, 13)) {
            val corners = doubleArrayOf(250.0, 240.0, 250.0 + 30 * (boardSize - 1), 246.0, 244.0 + 30 * (boardSize - 1), 240.0 + 30 * (boardSize - 1), 242.0, 236.0 + 30 * (boardSize - 1))
            val photo = TestPictures.photo(width = 900, height = 900, corners = corners, boardSize = boardSize)

            val whole = GridGrow.check(photo, corners.toList(), boardSize)

            assertFalse("a $boardSize x $boardSize board", whole.wasGrown)
            assertEquals(boardSize, whole.boardSize)
            assertEquals(corners.toList(), whole.corners)
        }
    }

    @Test
    fun `parts of real boards in real photos grow to the whole board`() {
        // 19 x 19 boards: with printed coordinates and the reflection of a lamp; blurred, with about 100 stones.
        val photos = listOf(
            Triple("img0822", 1280 to 1228, doubleArrayOf(76.8, 90.9, 1173.4, 59.8, 1216.5, 1145.9, 85.2, 1173.5)),
            Triple("img0811", 602 to 626, doubleArrayOf(27.5, 38.6, 564.6, 26.5, 569.5, 599.4, 45.9, 596.4)),
        )
        for ((name, size, board) in photos) {
            val photo = BgrImage(File("testdata/$name.bgr.raw").readBytes(), size.first, size.second, Placement(1f))
            val cellOfIt = (board[2] - board[0]) / 18
            for ((first, lines) in listOf(0.0 to 13, 6.0 to 13, 3.0 to 13, 5.0 to 9)) {
                val part = GridShape(board, boardSize = 19).cornersOfPart(first, first, first + lines - 1, first + lines - 1)!!

                val (grownTo, corners) = grownAndRepaired(photo, part.toList(), lines)

                assertEquals("$name, $lines lines from line $first", 19, grownTo)
                val apart = corners.indices.maxOf { abs(corners[it] - board[it]) } / cellOfIt
                assertTrue("$name, $lines lines from line $first: ends $apart cells from the board's grid", apart < 0.25)
            }
        }
    }

    @Test
    fun `a real 9 x 9 board on a wooden floor stays 9 x 9`() {
        // The planks of the floor are dark lines too - but not at the distances of the grid.
        val grids = mapOf(
            "img0821" to listOf(221.3, 409.1, 738.8, 409.4, 785.4, 954.3, 164.8, 951.2), // with four stones
            "img0820" to listOf(98.3, 258.8, 744.7, 353.2, 779.3, 902.5, 161.6, 892.2), // empty; the recogniser's grid is askew here
        )
        for ((name, grid) in grids) {
            val photo = BgrImage(File("testdata/$name.bgr.raw").readBytes(), width = 960, height = 1280, Placement(1f))

            val whole = GridGrow.check(photo, grid, boardSize = 9)

            assertFalse(name, whole.wasGrown)
            assertEquals(grid, whole.corners)
        }
    }

    @Test
    fun `a small board on a table with a busy pattern stays small`() {
        // The real picture, but only 13 x 13 (and 9 x 9) lines of it are left: the rest is covered with noise.
        val shape = GridShape(right.toDoubleArray(), boardSize = 19)
        for ((first, boardSize) in listOf(0.0 to 13, 5.0 to 9)) {
            val last = first + boardSize - 1
            val board = shape.cornersOfPart(first, first, last, last)!!
            val withItsEdge = shape.cornersOfPart(first - 0.6, first - 0.6, last + 0.6, last + 0.6)!!
            for (noise in listOf(0.0, 12.0, 40.0)) {
                val photo = TestPictures.coveredOutside(screen, keep = withItsEdge, brightness = 150, noise = noise)

                val whole = GridGrow.check(photo, board.toList(), boardSize)

                assertFalse("a $boardSize x $boardSize board, noise $noise", whole.wasGrown)
            }
        }
    }

    @Test
    fun `9 x 9 lines of a 13 x 13 board grow to 13, not to 19`() {
        val board = doubleArrayOf(250.0, 240.0, 610.0, 246.0, 604.0, 600.0, 242.0, 596.0)
        val photo = TestPictures.photo(width = 900, height = 900, corners = board, boardSize = 13)
        val part = GridShape(board, boardSize = 13).cornersOfPart(left = 3.0, top = 1.0, right = 11.0, bottom = 9.0)!!

        val whole = GridGrow.check(photo, part.toList(), boardSize = 9)

        assertEquals(13, whole.boardSize)
        assertTrue(whole.corners.indices.maxOf { abs(whole.corners[it] - board[it]) } < 2.0)
    }

    @Test
    fun `a grid of the biggest size and a grid on a picture without lines stay as they are`() {
        assertFalse(GridGrow.check(screen, right, boardSize = 19).wasGrown)

        val bareWood = BgrImage(ByteArray(600 * 600 * BgrPixels.BYTES_PER_PIXEL) { TestPictures.WOOD.toByte() }, 600, 600, Placement(1f))
        assertFalse(GridGrow.check(bareWood, listOf(200.0, 200.0, 400.0, 200.0, 400.0, 400.0, 200.0, 400.0), boardSize = 9).wasGrown)
    }
}
