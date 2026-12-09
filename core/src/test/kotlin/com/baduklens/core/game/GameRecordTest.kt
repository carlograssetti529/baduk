package com.baduklens.core.game

import com.baduklens.core.analysis.PositionHistory
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.positionOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRecordTest {

    private val start = Position.empty(9)

    @Test
    fun `a new record has no moves`() {
        val record = GameRecord.startingFrom(start)

        assertEquals(start, record.current)
        assertFalse(record.canUndo)
        assertNull(record.lastMove)
    }

    @Test
    fun `moves are played in turn and remembered`() {
        val record = GameRecord.startingFrom(start).play(Point(2, 2))!!.play(Point(6, 6))!!

        assertEquals(Stone.BLACK, record.current.board[2, 2])
        assertEquals(Stone.WHITE, record.current.board[6, 6])
        assertEquals(Stone.BLACK, record.current.toPlay)
        assertEquals(Point(6, 6), record.lastMove)
        assertEquals(PositionHistory(start, listOf(Point(2, 2), Point(6, 6))), record.history())
    }

    @Test
    fun `a move the rules forbid is not played`() {
        val record = GameRecord.startingFrom(start).play(Point(2, 2))!!

        assertNull(record.play(Point(2, 2)))
        assertNull(record.play(Point(9, 9)))
    }

    @Test
    fun `undo takes back one move at a time`() {
        val one = GameRecord.startingFrom(start).play(Point(2, 2))!!
        val two = one.play(Point(6, 6))!!

        assertEquals(one, two.undo())
        assertEquals(GameRecord.startingFrom(start), two.undo().undo())
        assertEquals("undo at the start changes nothing", GameRecord.startingFrom(start), two.undo().undo().undo())
    }

    @Test
    fun `undo brings captured stones back`() {
        val beforeCapture = positionOf(Stone.BLACK, "WB.", "...", "...")
        val captured = GameRecord.startingFrom(beforeCapture).play(Point(0, 1))!!
        assertNull(captured.current.board[0, 0])

        assertEquals(Stone.WHITE, captured.undo().current.board[0, 0])
    }

    @Test
    fun `a pass is a move without a point`() {
        val record = GameRecord.startingFrom(start).pass()

        assertEquals(Stone.WHITE, record.current.toPlay)
        assertTrue(record.canUndo)
        assertNull(record.lastMove)
        assertEquals(listOf<Point?>(null), record.moves)
    }

    @Test
    fun `replay refuses a move the rules forbid`() {
        assertThrows(IllegalArgumentException::class.java) {
            GameRecord.replay(start, listOf(Point(2, 2), Point(2, 2)))
        }
    }
}
