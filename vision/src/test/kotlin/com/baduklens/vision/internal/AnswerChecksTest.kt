package com.baduklens.vision.internal

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.vision.RecognitionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** [AnswerChecks] on a painted photo of an empty 19 x 19 board; the stones come from a reader that always reads the same. */
class AnswerChecksTest {

    private val board = doubleArrayOf(110.0, 100.0, 650.0, 112.0, 642.0, 646.0, 102.0, 636.0)
    private val photo = TestPictures.photo(width = 760, height = 750, corners = board, boardSize = 19)

    /** Counts how often the stones were read. Its picture of the board is plain grey: [LineCheck] has nothing to say. */
    private class Reader : StoneReader {
        var reads = 0

        override fun flatten(image: BgrImage, corners: DoubleArray, boardSize: Int): FlatBoard =
            FlatBoard(ByteArray(FlatBoard.byteCountFor(boardSize)) { 128.toByte() }, boardSize)

        override fun read(board: FlatBoard): StoneReading = reading(bigBoard(black = 40, white = 40)).also { reads++ }
    }

    private val reader = Reader()
    private val log = ArrayList<String>()
    private val checks = AnswerChecks(SecondLook(reader)) { log += it }

    private fun answer(status: String, size: Int = 19, corners: List<Double>? = board.toList()): ByteArray {
        val grid = corners?.let { "corners=${it.joinToString(",")}\n" }.orEmpty()
        return "status=$status\nsize=$size\nconfidence=0.8\nsource=texture\n$grid".toByteArray()
    }

    /** How far, in pixels, the corner that is farthest from the board's own grid is. */
    private fun farthest(result: RecognitionResult.Found): Double {
        val found = result.corners.toList().flatMap { listOf(it.x.toDouble(), it.y.toDouble()) }
        return found.indices.maxOf { abs(found[it] - board[it]) }
    }

    @Test
    fun `a board the recogniser found is read with the second look`() {
        val result = checks.resultOf(answer("ok"), photo, gridMayMove = true) as RecognitionResult.Found

        assertEquals(Stone.BLACK, result.board[Point(0, 0)])
        assertEquals(80, result.board.stoneCount)
        assertFalse(result.needsCheck)
        assertEquals(1, reader.reads)
        assertEquals(1, log.size)
    }

    @Test
    fun `a grid the recogniser gave up on is used if the lines of the picture prove it`() {
        val oneLineBeside = board.map { it + 30.0 } // the lines of this board are 30 pixels apart

        for (grid in listOf(board.toList(), oneLineBeside)) {
            val result = checks.resultOf(answer("failed:ambiguous board size (margin 0.31)", corners = grid), photo, gridMayMove = true)

            result as RecognitionResult.Found
            assertTrue("ends ${farthest(result)} pixels from the board's grid", farthest(result) < 3.0)
            assertEquals(80, result.board.stoneCount)
            assertTrue("the user is asked to compare it with the photo", result.needsCheck)
        }
        assertTrue(log.all { "prove the grid" in it && "do not prove" !in it })
    }

    @Test
    fun `a grid the recogniser gave up on is not used if the lines do not prove it`() {
        // 9 lines over the lines 1, 3, ... 17 of the board: every line is there, and so is one between any two
        val everySecondLine = GridShape(board, boardSize = 19).cornersOfPart(1.0, 1.0, 17.0, 17.0)!!.toList()

        val result = checks.resultOf(answer("failed:ambiguous board size (margin 0.31)", size = 9, corners = everySecondLine), photo, gridMayMove = true)

        result as RecognitionResult.NotFound
        assertEquals("ambiguous board size (margin 0.31)", result.reason)
        assertTrue("the grid is still handed on, as a start for the user's corners", result.corners != null)
        assertEquals(0, reader.reads)
        assertTrue("do not prove the grid" in log.single())
    }

    @Test
    fun `with corners placed by the user, a grid the recogniser gave up on is never used`() {
        val result = checks.resultOf(answer("failed:stone lattice continues off-board (14 aligned stones)"), photo, gridMayMove = false)

        assertTrue(result is RecognitionResult.NotFound)
        assertEquals(0, reader.reads)
    }

    @Test
    fun `no board, and no answer at all`() {
        val noBoard = checks.resultOf(answer("failed:no board found", size = 0, corners = null), photo, gridMayMove = true) as RecognitionResult.NotFound
        val noAnswer = checks.resultOf(null, photo, gridMayMove = true) as RecognitionResult.NotFound

        assertEquals("no board found", noBoard.reason)
        assertNull(noBoard.corners)
        assertEquals("out_of_memory", noAnswer.reason)
        assertEquals(0, reader.reads)
    }
}
