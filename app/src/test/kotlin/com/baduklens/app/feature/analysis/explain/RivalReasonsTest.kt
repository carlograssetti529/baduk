package com.baduklens.app.feature.analysis.explain

import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RivalReasonsTest {

    private val a = candidate(Point(0, 0), label = "A", winrate = 0.60, scoreLead = 3.0)
    private val b = candidate(Point(1, 1), label = "B", winrate = 0.55, scoreLead = 3.5)
    private val c = candidate(Point(2, 2), label = "C", winrate = 0.40, scoreLead = -1.0)

    @Test
    fun `the best move is set against the second, every other move against the best`() {
        val moves = listOf(a, b, c)

        assertEquals(listOf(Reason.NextBest(b, points = -0.5, winrate = 0.60 - 0.55)), RivalReasons.of(moves, 0))
        assertEquals(listOf(Reason.BestIsBetter(a, points = -0.5, winrate = 0.60 - 0.55)), RivalReasons.of(moves, 1))
        assertEquals(listOf(Reason.BestIsBetter(a, points = 4.0, winrate = 0.60 - 0.40)), RivalReasons.of(moves, 2))
    }

    @Test
    fun `a move alone, or one that is not in the list, has no rival`() {
        assertTrue(RivalReasons.of(listOf(a), 0).isEmpty())
        assertTrue(RivalReasons.of(listOf(a, b), 5).isEmpty())
        assertTrue(RivalReasons.of(emptyList(), 0).isEmpty())
    }
}
