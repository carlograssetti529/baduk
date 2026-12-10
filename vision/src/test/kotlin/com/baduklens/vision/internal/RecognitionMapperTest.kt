package com.baduklens.vision.internal

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.vision.ImagePoint
import com.baduklens.vision.RecognitionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecognitionMapperTest {

    private val corners = listOf(10.0, 20.0, 110.0, 20.0, 110.0, 120.0, 10.0, 120.0)
    private val rows = listOf(".B.", "...", "W..")

    private fun answer(
        status: String = "ok",
        size: Int = 3,
        confidence: Double = 0.9,
        source: String = "slab",
        corners: List<Double>? = this.corners,
        rows: List<String> = this.rows,
    ) = NativeRecognition(status, size, confidence, source, corners, rows)

    private fun found(answer: NativeRecognition, look: Look? = null) =
        RecognitionMapper.toResult(answer, look, Placement(1f)) as RecognitionResult.Found

    private fun notFound(answer: NativeRecognition, look: Look? = null) =
        RecognitionMapper.toResult(answer, look, Placement(1f)) as RecognitionResult.NotFound

    @Test
    fun `a good answer becomes a board with corners in photo pixels`() {
        val result = RecognitionMapper.toResult(answer(), look = null, Placement(scale = 2f, left = 5f, top = 7f))

        result as RecognitionResult.Found
        assertEquals(Stone.BLACK, result.board[Point(1, 0)])
        assertEquals(Stone.WHITE, result.board[Point(0, 2)])
        assertEquals(2, result.board.stoneCount)
        assertEquals(ImagePoint(25f, 47f), result.corners.topLeft)
        assertEquals(ImagePoint(225f, 247f), result.corners.bottomRight)
        assertFalse(result.needsCheck)
    }

    @Test
    fun `the second look decides the stones, the doubtful points and whether to ask for a check`() {
        val secondRows = listOf(".B.", ".W.", "W..")
        val solid = found(answer(), Look(reading(secondRows), fromRepairedPicture = false))
        val doubtful = found(answer(), Look(reading(secondRows, confidence = 0.3, unsure = setOf(Point(2, 2))), fromRepairedPicture = false))
        val repaired = found(answer(), Look(reading(secondRows), fromRepairedPicture = true))

        assertEquals(Stone.WHITE, solid.board[Point(1, 1)])
        assertFalse(solid.needsCheck)
        assertTrue(solid.unsure.isEmpty())

        assertTrue(doubtful.needsCheck)
        assertEquals(listOf(Point(2, 2)), doubtful.unsure)
        assertEquals(0.3, doubtful.confidence, 0.0)

        assertTrue("a repaired picture is always worth a look by the user", repaired.needsCheck)
    }

    @Test
    fun `a grid that had to be moved onto the lines asks for a check`() {
        val look = Look(reading(rows), fromRepairedPicture = false)

        val moved = RecognitionMapper.toResult(answer(), look, Placement(1f), gridWasMoved = true) as RecognitionResult.Found
        val kept = RecognitionMapper.toResult(answer(), look, Placement(1f)) as RecognitionResult.Found

        assertTrue(moved.needsCheck)
        assertFalse(kept.needsCheck)
    }

    @Test
    fun `a board the recogniser did not trust is still shown, for checking`() {
        val unsure = answer(status = "failed:low_confidence", confidence = 0.01)

        assertTrue(found(unsure, Look(reading(rows, confidence = 0.01), fromRepairedPicture = false)).needsCheck)
        assertTrue("without a second look its own reading is used", found(unsure).needsCheck)
        assertEquals("low_confidence", notFound(unsure.copy(rows = emptyList())).reason)
    }

    @Test
    fun `without a second look only an unsure read from hand-placed corners asks for a check`() {
        fun needsCheck(source: String, confidence: Double) = found(answer(source = source, confidence = confidence)).needsCheck

        assertTrue(needsCheck("user", 0.2))
        assertTrue("the recogniser adds a suffix when it refits the grid", needsCheck("user+a", 0.2))
        assertFalse(needsCheck("user", 0.6))
        assertFalse("its own finds have passed its own checks", needsCheck("slab", 0.05))
    }

    @Test
    fun `a grid the recogniser gave up on becomes a board only if it was proven, and then asks for a check`() {
        val givenUp = answer(status = "failed:ambiguous board size", rows = emptyList())
        val look = Look(reading(rows), fromRepairedPicture = false)

        val proven = RecognitionMapper.toResult(givenUp, look, Placement(1f), gridWasProven = true) as RecognitionResult.Found

        assertEquals(Stone.BLACK, proven.board[Point(1, 0)])
        assertTrue(proven.needsCheck)
        assertEquals("not proven", "ambiguous board size", notFound(givenUp, look).reason)
        val unread = RecognitionMapper.toResult(givenUp, look = null, Placement(1f), gridWasProven = true) as RecognitionResult.NotFound
        assertEquals("proven, but the stones could not be read", "ambiguous board size", unread.reason)
    }

    @Test
    fun `a second look is possible only when the grid and its size are known`() {
        assertTrue(RecognitionMapper.hasReadableGrid(answer()))
        assertTrue(RecognitionMapper.hasReadableGrid(answer(status = "failed:low_confidence")))
        assertFalse(RecognitionMapper.hasReadableGrid(answer(status = "failed:no_board")))
        assertFalse(RecognitionMapper.hasReadableGrid(answer(corners = null)))
        assertFalse(RecognitionMapper.hasReadableGrid(answer(size = 0)))
        assertFalse(RecognitionMapper.hasReadableGrid(answer(size = 25)))
    }

    @Test
    fun `a grid the recogniser gave up on is looked at only where that is asked for`() {
        val givenUp = answer(status = "failed:ambiguous board size")

        assertFalse(RecognitionMapper.hasReadableGrid(givenUp))
        assertTrue(RecognitionMapper.hasReadableGrid(givenUp, orDoubted = true))
        assertFalse(RecognitionMapper.hasReadableGrid(givenUp.copy(corners = null), orDoubted = true))
        assertFalse(RecognitionMapper.hasReadableGrid(givenUp.copy(boardSize = 0), orDoubted = true))
    }

    @Test
    fun `a failure keeps the reason and any corners that were found`() {
        val result = notFound(answer(status = "failed:ambiguous board size", size = 0, rows = emptyList()))

        assertEquals("ambiguous board size", result.reason)
        assertEquals(ImagePoint(10f, 20f), result.corners?.topLeft)
    }

    @Test
    fun `an answer that does not form a board is not trusted`() {
        assertEquals("unusable_result", notFound(answer(rows = listOf(".B.", "..."))).reason)
        assertEquals("unusable_result", notFound(answer(rows = listOf(".B.", "....", "W.."))).reason)
        assertEquals("unusable_result", notFound(answer(size = 25, rows = List(25) { ".".repeat(25) })).reason)
        assertEquals("unusable_result", notFound(answer(corners = null)).reason)
        assertNull(notFound(answer(corners = null)).corners)
    }

    @Test
    fun `confidence stays between 0 and 1`() {
        assertEquals(1.0, found(answer(confidence = 1.7)).confidence, 0.0)
    }
}
