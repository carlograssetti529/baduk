package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.SearchState
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ComparisonTest {

    private val position = position(Stone.BLACK, "B....", ".W...", ".....", ".....", ".....")
    private val move = Point(2, 2)

    // What changes hands: Black's stone, White's stone and three empty points next to it.
    private val changing = listOf(Point(0, 0), Point(1, 1), Point(2, 1), Point(1, 2), Point(2, 2))
    private val ifBlackFirst = forecast(*changing.map { it to 0.9f }.toTypedArray())
    private val ifWhiteFirst = forecast(*changing.map { it to -0.5f }.toTypedArray())

    @Test
    fun `stones, area, worth and the opponent's move are worked out from the two forecasts`() {
        val black = candidate(move, scoreLead = 10.0, ownership = ifBlackFirst)
        val white = opponentFirst(Stone.WHITE, line = listOf(move, Point(3, 3)), blackScoreLead = -2.0, ownership = ifWhiteFirst)

        val comparison = Comparison.of(position, black, white)

        assertEquals(
            listOf(Reason.Kills(1), Reason.Saves(1), Reason.GainsArea(3), Reason.Worth(12.0), Reason.OpponentsMove("C3", isSamePoint = true)),
            comparison.reasons,
        )
        assertEquals(move, comparison.reply!!.move)
        assertEquals(5, comparison.shift!!.points.size)
    }

    @Test
    fun `for White the numbers are read from White's side`() {
        val whiteToPlay = position.copy(toPlay = Stone.WHITE)
        val white = candidate(move, scoreLead = 3.0, ownership = ifWhiteFirst.map { it * 1.8f })
        val black = opponentFirst(Stone.BLACK, line = listOf(Point(3, 3)), blackScoreLead = 4.0, ownership = ifBlackFirst)

        val reasons = Comparison.of(whiteToPlay, white, black).reasons

        assertTrue(Reason.Kills(1) in reasons && Reason.Saves(1) in reasons)
        assertTrue("3 ahead against 4 behind", Reason.Worth(7.0) in reasons)
        assertTrue(Reason.OpponentsMove("D2", isSamePoint = false) in reasons)
    }

    @Test
    fun `without forecasts only worth and the opponent's move are left`() {
        val black = candidate(move, scoreLead = 1.5)
        val white = opponentFirst(Stone.WHITE, line = listOf(Point(1, 3)), blackScoreLead = 1.0, ownership = ifWhiteFirst)

        val comparison = Comparison.of(position, black, white)

        assertEquals(listOf(Reason.Worth(0.5), Reason.OpponentsMove("B2", isSamePoint = false)), comparison.reasons)
        assertNull(comparison.shift)
    }

    @Test
    fun `there is nothing to compare before the search is done or for a pass`() {
        val black = candidate(move, ownership = ifBlackFirst)
        val done = opponentFirst(Stone.WHITE, line = listOf(move), ownership = ifWhiteFirst)
        val running = SearchState.Running((done as SearchState.Finished).result, maxVisits = 10)

        assertSame(Comparison.NONE, Comparison.of(position, black, SearchState.Idle))
        assertSame(Comparison.NONE, Comparison.of(position, black, running))
        assertSame(Comparison.NONE, Comparison.of(position, candidate(null), done))
        assertTrue(Comparison.NONE.reasons.isEmpty())
    }

    @Test
    fun `an opponent who would rather pass has nothing to gain here`() {
        val black = candidate(move, ownership = ifBlackFirst)

        val comparison = Comparison.of(position, black, opponentFirst(Stone.WHITE, line = listOf(null), ownership = ifWhiteFirst))

        assertEquals(listOf(Reason.OpponentWouldPass), comparison.reasons)
        assertNull("so there is no second picture", comparison.reply)
        assertNull(comparison.shift)
    }
}
