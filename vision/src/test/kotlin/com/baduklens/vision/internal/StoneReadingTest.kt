package com.baduklens.vision.internal

import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class StoneReadingTest {

    @Test
    fun `stones are counted and close calls are listed row by row`() {
        val reading = StoneReading(
            rows = listOf("B.W", "...", "WW."),
            confidence = 0.1,
            legacyConfidence = 0.1,
            certainty = listOf(doubleArrayOf(0.9, 0.19, 0.9), doubleArrayOf(0.2, 0.9, 0.9), doubleArrayOf(0.9, 0.9, 0.0)),
        )

        assertEquals(1, reading.blackStones)
        assertEquals(3, reading.whiteStones)
        assertEquals("0.2 itself is sure enough", listOf(Point(1, 0), Point(2, 2)), reading.unsurePoints)
    }

    @Test
    fun `trust follows the recogniser's two limits`() {
        fun trusted(confidence: Double, legacy: Double) = reading(listOf("..", ".."), confidence, legacy).isTrusted

        assertTrue(trusted(0.05, 0.05))
        assertFalse("below the floor", trusted(0.04, 0.04))
        assertFalse("the older rule doubts, and the new one is not sure enough to overrule it", trusted(0.30, 0.01))
        assertTrue("the new rule is sure enough to overrule the older one", trusted(0.50, 0.01))
    }

    @Test
    fun `many stones of one colour and next to none of the other is lopsided`() {
        fun lopsided(black: Int, white: Int) = reading(bigBoard(black, white)).isLopsided

        assertTrue(lopsided(50, 0))
        assertTrue(lopsided(0, 23))
        assertTrue(lopsided(30, 5))
        assertFalse(lopsided(30, 6))
        assertFalse("nine handicap stones are a normal position", lopsided(9, 0))
        assertFalse(lopsided(45, 45))
    }

    @Test
    fun `a solid reading is trusted, balanced and without close calls`() {
        assertTrue(reading(bigBoard(40, 40)).isSolid)
        assertFalse(reading(bigBoard(40, 40), confidence = 0.01).isSolid)
        assertFalse(reading(bigBoard(40, 0)).isSolid)
        assertFalse(reading(bigBoard(40, 40), unsure = firstPoints(1)).isSolid)
    }

    @Test
    fun `emptied points become empty and doubtful, and nothing else changes`() {
        val before = reading(listOf("WB.", ".W.", "..."))

        val after = before.withEmptied(setOf(Point(1, 1)))

        assertEquals(listOf("WB.", "...", "..."), after.rows)
        assertEquals(listOf(Point(1, 1)), after.unsurePoints)
        assertEquals(1, after.whiteStones)
        assertEquals(before.confidence, after.confidence, 0.0)
        assertEquals(listOf(Point(0, 0)), after.pointsWith('W'))
        assertSame("nothing to empty: the same reading", before, before.withEmptied(emptySet()))
    }

    @Test
    fun `a reading without a single stone is not solid`() {
        val nothing = reading(bigBoard(0, 0))

        assertTrue(nothing.isEmpty)
        assertFalse("the stones were more likely missed than absent", nothing.isSolid)
        assertFalse(reading(bigBoard(1, 0)).isEmpty)
        assertTrue("one stone is a position", reading(bigBoard(1, 0)).isSolid)
    }
}
