package com.baduklens.core.play

import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HandicapStonesTest {

    @Test
    fun `fewer than two stones are none`() {
        assertEquals(emptyList<Point>(), HandicapStones.of(19, 0))
        assertEquals(emptyList<Point>(), HandicapStones.of(19, 1))
    }

    @Test
    fun `two stones stand in opposite corners`() {
        assertEquals(listOf(Point(15, 3), Point(3, 15)), HandicapStones.of(19, 2))
    }

    @Test
    fun `an odd number of five or more has a stone in the centre`() {
        val centre = Point(9, 9)
        assertEquals(setOf(5, 7, 9), (2..9).filter { centre in HandicapStones.of(19, it) }.toSet())
    }

    @Test
    fun `nine stones fill the star points`() {
        val lines = listOf(3, 9, 15)
        assertEquals(lines.flatMap { x -> lines.map { y -> Point(x, y) } }.toSet(), HandicapStones.of(19, 9).toSet())
    }

    @Test
    fun `a small board has its stones on the third line`() {
        assertEquals(listOf(Point(6, 2), Point(2, 6), Point(6, 6), Point(2, 2), Point(4, 4)), HandicapStones.of(9, 5))
    }

    @Test
    fun `every handicap of every size is that many different points of the board`() {
        for (size in GameSetup.SIZES) for (count in 2..GameSetup.maxHandicap(size)) {
            val stones = HandicapStones.of(size, count)
            assertEquals("$count stones on $size lines", count, stones.toSet().size)
            assertTrue(stones.all { it.x in 0 until size && it.y in 0 until size })
            // A bigger handicap keeps the corner stones of the smaller one.
            assertTrue(stones.containsAll(HandicapStones.of(size, minOf(count, 4))))
        }
    }
}
