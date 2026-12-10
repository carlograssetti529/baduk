package com.baduklens.app.feature.lesson

import com.baduklens.app.feature.lesson.LessonFixtures.at
import com.baduklens.app.feature.lesson.LessonFixtures.sessionAt
import com.baduklens.app.ui.board.BoardWindow
import com.baduklens.app.ui.board.VariationStone
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonBoardsTest {

    private fun boardOf(session: LessonSession): LessonBoard = LessonBoards.of(session.step, session.progress)!!

    @Test
    fun `a page shows its numbered moves as numbered stones and what they capture faintly`() {
        val picture = boardOf(sessionAt(LessonFixtures.INTRO))
        val marks = picture.decorations

        assertEquals("the stones before the moves", Stone.WHITE, picture.board[at("E4")])
        assertEquals(listOf(VariationStone(at("E3"), Stone.BLACK, 1)), marks.variation)
        assertEquals(setOf(at("E4")), marks.captured)
        assertEquals(setOf(at("D4")), marks.marked)
        assertEquals(mapOf(at("E7") to "a"), marks.letters)
        assertEquals(setOf(at("G7")), marks.attention)
        assertFalse(marks.showCoordinates)
        assertNull("the whole board is shown", picture.window)
    }

    @Test
    fun `a corner of the large board is shown as a window`() {
        val picture = boardOf(sessionAt(LessonFixtures.CORNER))
        assertEquals(19, picture.board.size)
        assertEquals(BoardWindow(left = 10, top = 0, lines = 9), picture.window)
    }

    @Test
    fun `a step without a board has no picture`() {
        val words = sessionAt(LessonFixtures.WORDS)
        assertNull(LessonBoards.of(words.step, words.progress))
    }

    @Test
    fun `a problem hides the answer that is written into its board`() {
        val marks = boardOf(sessionAt(LessonFixtures.CHASE)).decorations
        assertTrue(marks.variation.isEmpty())
        assertTrue(marks.letters.isEmpty())
        assertTrue(marks.attention.isEmpty())
        assertNull(marks.lastMove)
    }

    @Test
    fun `the learner's stone is shown alone before the lesson replies`() {
        val played = sessionAt(LessonFixtures.CHASE).tap(at("C2"))
        val before = boardOf(played)
        assertEquals(Stone.BLACK, before.board[at("C2")])
        assertNull("White has not answered yet", before.board[at("D1")])
        assertEquals(at("C2"), before.decorations.lastMove)

        val after = boardOf(played.replied())
        assertEquals(Stone.WHITE, after.board[at("D1")])
        assertEquals(at("D1"), after.decorations.lastMove)
    }

    @Test
    fun `the right move gets a ring when the learner asked for the answer`() {
        val shown = sessionAt(LessonFixtures.CHASE).tap(at("A1")).showAnswer()
        assertEquals(setOf(at("C2")), boardOf(shown).decorations.attention)

        // While the reply is on its way there is no ring; then the next right move has it.
        val played = shown.tap(at("C2"))
        assertTrue(boardOf(played).decorations.attention.isEmpty())
        assertEquals(setOf(at("E1")), boardOf(played.replied()).decorations.attention)
    }

    @Test
    fun `a tap step rings the right point once the learner found it or asked for it`() {
        val start = sessionAt(LessonFixtures.WEAKEST)
        assertTrue(boardOf(start).decorations.attention.isEmpty())
        assertTrue("a wrong tap leaves no mark", boardOf(start.tap(at("D4"))).decorations.attention.isEmpty())
        assertEquals(setOf(at("E4")), boardOf(start.tap(at("E4"))).decorations.attention)
        assertEquals(setOf(at("E4")), boardOf(start.showAnswer()).decorations.attention)
    }
}
