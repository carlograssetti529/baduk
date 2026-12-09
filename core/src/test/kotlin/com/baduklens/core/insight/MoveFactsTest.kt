package com.baduklens.core.insight

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.positionOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveFactsTest {

    @Test
    fun `a quiet move has nothing to report`() {
        val facts = MoveFactsFinder.of(positionOf(Stone.BLACK, ".....", ".....", ".....", ".....", "....."), Point(2, 2))!!

        assertEquals(MoveFacts(emptyList(), false, emptyList(), emptyList(), 0, 0, liberties = 4), facts)
    }

    @Test
    fun `captured stones are listed`() {
        val position = positionOf(
            Stone.BLACK,
            ".BB..",
            "BWW..",
            ".BB..",
            ".....",
            ".....",
        )
        val facts = MoveFactsFinder.of(position, Point(3, 1))!!

        assertEquals(setOf(Point(1, 1), Point(2, 1)), facts.captured.toSet())
        assertFalse(facts.startsKo)
    }

    @Test
    fun `taking one stone with a stone that can be taken back is a ko`() {
        val position = positionOf(
            Stone.BLACK,
            ".BW..",
            "BW.W.",
            ".BW..",
            ".....",
            ".....",
        )
        val facts = MoveFactsFinder.of(position, Point(2, 1))!!

        assertEquals(listOf(Point(1, 1)), facts.captured)
        assertTrue(facts.startsKo)
        assertEquals(1, facts.liberties)
    }

    @Test
    fun `stones left with one liberty are in atari`() {
        val position = positionOf(
            Stone.BLACK,
            ".BB..",
            "BWW..",
            ".B...",
            ".....",
            ".....",
        )
        val facts = MoveFactsFinder.of(position, Point(2, 2))!!

        assertEquals(setOf(Point(1, 1), Point(2, 1)), facts.inAtari.toSet())
        assertTrue(facts.captured.isEmpty())
    }

    @Test
    fun `stones that could be captured and now have room are rescued`() {
        val position = positionOf(
            Stone.BLACK,
            ".W...",
            "WB...",
            ".W...",
            ".....",
            ".....",
        )
        val rescued = MoveFactsFinder.of(position, Point(2, 1))!!

        assertEquals(listOf(Point(1, 1)), rescued.rescued)
        assertEquals(3, rescued.liberties)
    }

    @Test
    fun `running into another dead end rescues nothing`() {
        val position = positionOf(
            Stone.BLACK,
            ".WW..",
            "WB.W.",
            ".W...",
            ".....",
            ".....",
        )
        val facts = MoveFactsFinder.of(position, Point(2, 1))!!

        assertTrue(facts.rescued.isEmpty())
        assertEquals(1, facts.liberties)
    }

    @Test
    fun `joined groups and groups kept apart are counted`() {
        val position = positionOf(
            Stone.BLACK,
            ".....",
            "..W..",
            ".B.B.",
            "..W..",
            ".....",
        )
        val black = MoveFactsFinder.of(position, Point(2, 2))!!
        val white = MoveFactsFinder.of(position.copy(toPlay = Stone.WHITE), Point(2, 2))!!

        assertEquals(2, black.groupsJoined)
        assertEquals(2, black.groupsKeptApart)
        assertEquals(2, white.groupsJoined)
        assertEquals(2, white.groupsKeptApart)
    }

    @Test
    fun `one group that touches the point twice is not joined to itself`() {
        val position = positionOf(
            Stone.BLACK,
            ".....",
            ".BB..",
            ".B...",
            ".....",
            ".....",
        )
        assertEquals(0, MoveFactsFinder.of(position, Point(2, 2))!!.groupsJoined)
    }

    @Test
    fun `a move the rules do not allow has no facts`() {
        val position = positionOf(Stone.BLACK, ".W...", "W....", ".....", ".....", ".....")

        assertNull("suicide", MoveFactsFinder.of(position, Point(0, 0)))
        assertNull("occupied", MoveFactsFinder.of(position, Point(1, 0)))
    }
}
