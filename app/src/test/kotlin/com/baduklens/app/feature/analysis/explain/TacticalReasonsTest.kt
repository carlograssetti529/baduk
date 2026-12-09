package com.baduklens.app.feature.analysis.explain

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalReasonsTest {

    @Test
    fun `a capture is the only thing said about a plain capture`() {
        val position = position(Stone.BLACK, ".BB..", "BWW..", ".BB..", ".....", ".....")

        assertEquals(listOf(Reason.Captures(2)), TacticalReasons.of(position, candidate(Point(3, 1))))
    }

    @Test
    fun `taking a ko is named as such`() {
        val position = position(Stone.BLACK, ".BW..", "BW.W.", ".BW..", ".....", ".....")

        val reasons = TacticalReasons.of(position, candidate(Point(2, 1)))

        assertEquals(Reason.TakesKo, reasons.first())
        assertTrue("the stone that took the ko is not called a sacrifice", Reason.Sacrifice !in reasons)
        assertTrue(Reason.Atari(1) in reasons) // the white stone at C5 has one liberty left
    }

    @Test
    fun `saving stones and joining groups are both reported`() {
        val position = position(Stone.BLACK, ".W...", "WB.B.", ".W...", ".....", ".....")

        assertEquals(listOf(Reason.Rescues(1), Reason.Joins(2)), TacticalReasons.of(position, candidate(Point(2, 1))))
    }

    @Test
    fun `a stone that can be taken at once is a sacrifice, and it sits between the opponent's groups`() {
        val position = position(Stone.BLACK, ".W...", "W.W..", ".....", ".....", ".....")

        assertEquals(listOf(Reason.Cuts(3), Reason.Sacrifice), TacticalReasons.of(position, candidate(Point(1, 1))))
    }

    @Test
    fun `captures later in the expected sequence get their own line`() {
        val position = position(Stone.BLACK, ".BW..", "BW...", ".B...", ".....", "...WB")
        val takesAndLoses = candidate(Point(2, 1), variation = listOf(Point(2, 1), Point(4, 3)))
        val takesOnly = candidate(Point(2, 1))

        assertTrue(Reason.LineCaptures(byMover = 1, byOpponent = 1) in TacticalReasons.of(position, takesAndLoses))
        assertTrue(TacticalReasons.of(position, takesOnly).none { it is Reason.LineCaptures })
    }

    @Test
    fun `a pass and a move the rules do not allow have no such reasons`() {
        val position = position(Stone.BLACK, ".W...", "W....", ".....", ".....", ".....")

        assertTrue(TacticalReasons.of(position, candidate(null)).isEmpty())
        assertTrue("suicide", TacticalReasons.of(position, candidate(Point(0, 0))).isEmpty())
    }
}
