package com.baduklens.app.data.play

import com.baduklens.core.play.MistakeText
import org.junit.Assert.assertEquals
import org.junit.Test

class MistakeLinesTest {

    @Test
    fun `the book is read back as it was written`() {
        val book = listOf(Mistakes.capture(gameId = 2, moveNumber = 9), Mistakes.capture(gameId = 1, moveNumber = 5))

        assertEquals(book, MistakeLines.read(MistakeLines.write(book)))
    }

    @Test
    fun `the newest game comes first, and in a game the biggest mistake`() {
        val old = Mistakes.capture(gameId = 1, moveNumber = 5, lost = 9.0)
        val small = Mistakes.capture(gameId = 2, moveNumber = 3, lost = 4.0)
        val big = Mistakes.capture(gameId = 2, moveNumber = 30, lost = 12.0)

        assertEquals(listOf(big, small, old), MistakeLines.read(MistakeLines.write(listOf(old, small, big))))
    }

    @Test
    fun `a line that cannot be read is left out`() {
        val lines = MistakeLines.write(listOf(Mistakes.capture())) + "nothing of use"

        assertEquals(listOf(Mistakes.capture()), MistakeLines.read(lines))
    }

    @Test
    fun `a mistake that is in the book is not written twice`() {
        val known = Mistakes.capture(gameId = 1, moveNumber = 5, lost = 6.0)
        val again = known.copy(lost = 7.5)
        val new = Mistakes.capture(gameId = 1, moveNumber = 11)

        assertEquals("the one in the book stays as it is", listOf(known, new), MistakeLines.with(listOf(known), listOf(again, new)))
    }

    @Test
    fun `the oldest mistakes make room`() {
        val full = (1..MistakeLines.KEPT).map { Mistakes.capture(gameId = it.toLong()) }
        val book = MistakeLines.with(full, listOf(Mistakes.capture(gameId = 500)))

        assertEquals(MistakeLines.KEPT, book.size)
        assertEquals(500L, book.first().gameId)
        assertEquals("the oldest game is gone", 2L, book.last().gameId)
    }

    @Test
    fun `a line of the book is a mistake as text`() {
        assertEquals(setOf(MistakeText.write(Mistakes.capture())), MistakeLines.write(listOf(Mistakes.capture())))
    }
}
