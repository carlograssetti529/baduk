package com.baduklens.core.insight

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.positionOf
import org.junit.Assert.assertEquals
import org.junit.Test

class LineFactsTest {

    private val position = positionOf(
        Stone.BLACK,
        ".BW..",
        "BW...",
        ".B...",
        ".....",
        "...WB",
    )

    @Test
    fun `captures are counted for the side that makes them`() {
        // Black takes B4 by playing C4; White takes E1 by playing E2.
        val facts = LineFactsFinder.of(position, listOf(Point(2, 1), Point(4, 3)))

        assertEquals(LineFacts(movesPlayed = 2, capturedByFirst = 1, capturedBySecond = 1), facts)
    }

    @Test
    fun `a pass uses up a turn`() {
        // Black passes, so it is White who plays C4 and nothing is taken.
        val facts = LineFactsFinder.of(position, listOf(null, Point(2, 1), null))

        assertEquals(LineFacts(movesPlayed = 3, capturedByFirst = 0, capturedBySecond = 0), facts)
    }

    @Test
    fun `the line ends at a move the rules do not allow`() {
        val facts = LineFactsFinder.of(position, listOf(Point(2, 1), Point(1, 0), Point(4, 4)))

        assertEquals("B5 is occupied", 1, facts.movesPlayed)
        assertEquals(1, facts.capturedByFirst)
    }

    @Test
    fun `an empty line changes nothing`() {
        assertEquals(LineFacts(0, 0, 0), LineFactsFinder.of(position, emptyList()))
    }
}
