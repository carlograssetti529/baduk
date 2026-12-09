package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.SearchState
import com.baduklens.app.ui.board.BoardWindow
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplanationBuilderTest {

    private val position = position(Stone.BLACK, "B....", ".W...", ".....", ".....", ".....")
    private val move = Point(2, 2)
    private val changing = listOf(Point(1, 1), Point(2, 1), Point(1, 2), Point(2, 2))
    private val best = candidate(
        move, label = "A", winrate = 0.7, scoreLead = 6.0,
        variation = listOf(move, Point(3, 2), Point(2, 3)),
        ownership = forecast(*changing.map { it to 0.9f }.toTypedArray(), Point(4, 4) to 0.7f),
    )
    private val second = candidate(Point(3, 3), label = "B", winrate = 0.6, scoreLead = 4.0)
    private val whiteFirst = opponentFirst(
        Stone.WHITE, line = listOf(Point(2, 1), move), blackScoreLead = -1.0,
        ownership = forecast(*changing.map { it to -0.8f }.toTypedArray(), Point(4, 4) to 0.6f),
    )

    @Test
    fun `before the comparison there is one picture and what is known at once`() {
        val explanation = ExplanationBuilder.build(position, listOf(best, second), index = 0, otherwise = SearchState.Idle)!!

        assertTrue(explanation.isBest)
        assertEquals(Stone.BLACK, explanation.mover)
        assertEquals(listOf(1, 2, 3), explanation.ifPlayed!!.stones.map { it.number })
        assertNull("nothing to shade yet", explanation.ifPlayed!!.forecast)
        assertTrue("nothing to mark yet", explanation.ifPlayed!!.marked.isEmpty())
        assertNull(explanation.ifNot)
        assertTrue(explanation.comparisonReasons.isEmpty())
        assertEquals(listOf(Reason.NextBest(second, points = 2.0, winrate = 0.7 - 0.6)), explanation.rivalReasons)
        assertFalse(explanation.isComparing)
        assertFalse(explanation.hasMarks)
    }

    @Test
    fun `while the engine compares, the card says so`() {
        val running = SearchState.Running(result = null, maxVisits = 10)

        assertTrue(ExplanationBuilder.build(position, listOf(best), 0, running)!!.isComparing)
        assertFalse("a pass is not compared", ExplanationBuilder.build(position, listOf(candidate(null)), 0, running)!!.isComparing)
    }

    @Test
    fun `after the comparison both pictures show the same part of the board and mark what changes`() {
        val explanation = ExplanationBuilder.build(position, listOf(best, second), index = 0, otherwise = whiteFirst)!!
        val played = explanation.ifPlayed!!
        val otherwise = explanation.ifNot!!

        assertEquals(BoardWindow.whole(5), played.window)
        assertEquals(played.window, otherwise.window)
        assertEquals("White starts the second picture", listOf(Stone.WHITE, Stone.BLACK), otherwise.stones.map { it.stone })
        assertEquals(listOf(Point(2, 1), move), otherwise.stones.map { it.point })

        fun at(forecast: List<Float>?, point: Point) = forecast!![point.y * 5 + point.x]
        assertEquals("the white stone whose life is at stake", setOf(Point(1, 1)), played.marked)
        assertEquals(played.marked, otherwise.marked)
        assertEquals(0.9f, at(played.forecast, Point(2, 1)))
        assertEquals(-0.8f, at(otherwise.forecast, Point(2, 1)))
        assertEquals("stones get a triangle, not shading", 0f, at(played.forecast, Point(1, 1)))
        assertEquals("a point whose owner does not change is not shaded", 0f, at(played.forecast, Point(4, 4)))
        assertTrue(explanation.hasMarks)
        assertTrue(Reason.Kills(1) in explanation.comparisonReasons)
        assertTrue(Reason.Worth(7.0) in explanation.comparisonReasons)
    }

    @Test
    fun `another move is told how far the best one is ahead`() {
        val explanation = ExplanationBuilder.build(position, listOf(best, second), index = 1, otherwise = SearchState.Idle)!!

        assertFalse(explanation.isBest)
        assertEquals(listOf(Reason.BestIsBetter(best, points = 2.0, winrate = 0.7 - 0.6)), explanation.rivalReasons)
    }

    @Test
    fun `a pass has no pictures, a single move no rival, and a move that is not in the list no explanation`() {
        val pass = ExplanationBuilder.build(position, listOf(candidate(null)), index = 0, otherwise = SearchState.Idle)

        assertNotNull(pass)
        assertNull(pass!!.ifPlayed)
        assertTrue(pass.rivalReasons.isEmpty())
        assertNull(ExplanationBuilder.build(position, listOf(best), index = 3, otherwise = SearchState.Idle))
    }
}
