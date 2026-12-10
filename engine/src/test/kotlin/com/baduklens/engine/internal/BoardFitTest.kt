package com.baduklens.engine.internal

import org.junit.Assert.assertEquals
import org.junit.Test

class BoardFitTest {

    @Test
    fun `a board runs on the smallest size that holds it`() {
        assertEquals(9, BoardFit.sizeFor(9))
        assertEquals(9, BoardFit.sizeFor(5))
        assertEquals(13, BoardFit.sizeFor(10))
        assertEquals(13, BoardFit.sizeFor(13))
        assertEquals(19, BoardFit.sizeFor(14))
        assertEquals(19, BoardFit.sizeFor(19))
    }

    @Test
    fun `no size is smaller than its board`() {
        for (board in 2..19) assert(BoardFit.sizeFor(board) >= board) { "board $board got ${BoardFit.sizeFor(board)}" }
    }

    @Test
    fun `a larger board always changes the engine`() {
        assertEquals(19, BoardFit.wanted(running = 9, boardSize = 19, othersSearching = false))
        assertEquals(19, BoardFit.wanted(running = 9, boardSize = 19, othersSearching = true))
        assertEquals(13, BoardFit.wanted(running = 9, boardSize = 11, othersSearching = true))
    }

    @Test
    fun `a smaller board changes the engine only while nobody else is searching`() {
        assertEquals(9, BoardFit.wanted(running = 19, boardSize = 9, othersSearching = false))
        assertEquals(19, BoardFit.wanted(running = 19, boardSize = 9, othersSearching = true))
        assertEquals(13, BoardFit.wanted(running = 13, boardSize = 9, othersSearching = true))
    }

    @Test
    fun `a board the engine already runs for changes nothing`() {
        for (others in listOf(false, true)) {
            assertEquals(9, BoardFit.wanted(running = 9, boardSize = 9, othersSearching = others))
            assertEquals(19, BoardFit.wanted(running = 19, boardSize = 17, othersSearching = others))
        }
    }

    @Test
    fun `a start nobody asked a board for takes the size of the last start`() {
        assertEquals(9, BoardFit.atStart(last = 9))
        assertEquals(13, BoardFit.atStart(last = 13))
        assertEquals(19, BoardFit.atStart(last = 19))
    }

    @Test
    fun `the very first start, or one after an unreadable file, takes the largest size`() {
        assertEquals(19, BoardFit.atStart(last = null))
        assertEquals(19, BoardFit.atStart(last = 7))
        assertEquals(19, BoardFit.atStart(last = 400))
    }
}
