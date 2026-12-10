package com.baduklens.core.play

import com.baduklens.core.model.Stone
import com.baduklens.core.play.PlayFixtures.at
import com.baduklens.core.play.PlayFixtures.move
import com.baduklens.core.play.PlayFixtures.result
import org.junit.Assert.assertEquals
import org.junit.Test

/** The engine is White in these games unless a test says otherwise: a lead of Black is written with a plus. */
class EngineTurnTest {

    private fun played(name: String?) = EngineDecision.Move(name?.let { at(it) })

    @Test
    fun `at full strength the engine plays its first choice`() {
        val search = result(Stone.WHITE, move("C3", -10.0), move("D4", -8.0))

        assertEquals(played("C3"), EngineTurn.decide(search, Opponent.FULL_STRENGTH, movesPlayed = 10))
    }

    @Test
    fun `a teacher that is not ahead plays its first choice`() {
        val behind = result(Stone.WHITE, move("C3", 2.0), move("D4", 4.0))
        val even = result(Stone.WHITE, move("C3", 0.0), move("D4", 0.0))

        assertEquals(played("C3"), EngineTurn.decide(behind, Opponent.TEACHER, movesPlayed = 10))
        assertEquals(played("C3"), EngineTurn.decide(even, Opponent.TEACHER, movesPlayed = 10))
    }

    @Test
    fun `a teacher that is ahead gives a few points back`() {
        // Ten points ahead. On a small board one move gives back four points at most: F6 would be too much.
        val search = result(Stone.WHITE, move("C3", -10.0), move("D4", -8.0), move("E5", -6.5), move("F6", -5.0))

        assertEquals(played("E5"), EngineTurn.decide(search, Opponent.TEACHER, movesPlayed = 10))
    }

    @Test
    fun `a teacher does not give the lead away`() {
        val search = result(Stone.WHITE, move("C3", -3.0), move("D4", -1.0), move("E5", 0.5))

        assertEquals(played("D4"), EngineTurn.decide(search, Opponent.TEACHER, movesPlayed = 10))
    }

    @Test
    fun `a teacher gives more on a large board`() {
        val search = result(Stone.WHITE, move("C3", -10.0, size = 19), move("D4", -4.5, size = 19), size = 19)

        assertEquals(EngineDecision.Move(at("D4", 19)), EngineTurn.decide(search, Opponent.TEACHER, movesPlayed = 10))
        assertEquals(listOf(4.0, 5.0, 6.0), listOf(9, 13, 19).map(EngineTurn::largestGift))
    }

    @Test
    fun `a teacher plays no move that looks odd and does not pass to be kind`() {
        val search = result(Stone.WHITE, move("C3", -10.0), move("A1", -7.0, prior = 0.01), move(null, -6.5), move("D4", -9.0, prior = 0.02))

        assertEquals(played("D4"), EngineTurn.decide(search, Opponent.TEACHER, movesPlayed = 10))
    }

    @Test
    fun `a teacher passes when the game is over`() {
        val search = result(Stone.WHITE, move(null, -10.0), move("D4", -8.0))

        assertEquals(played(null), EngineTurn.decide(search, Opponent.TEACHER, movesPlayed = 60))
    }

    @Test
    fun `a teacher that plays Black reads the numbers from its side`() {
        val search = result(Stone.BLACK, move("C3", 10.0), move("D4", 7.0), move("E5", 12.0))

        assertEquals(played("D4"), EngineTurn.decide(search, Opponent.TEACHER, movesPlayed = 10))
    }

    @Test
    fun `an engine that found no move passes`() {
        assertEquals(played(null), EngineTurn.decide(result(Stone.WHITE), Opponent.TEACHER, movesPlayed = 10))
    }

    @Test
    fun `the engine gives up a lost game late in the game`() {
        // Black is twenty points ahead and nearly sure to win; a small board is half full after forty moves.
        val lost = result(Stone.WHITE, move("C3", 20.0), blackWinrate = 0.99)

        assertEquals(EngineDecision.Resign, EngineTurn.decide(lost, Opponent.TEACHER, movesPlayed = 40))
        assertEquals(EngineDecision.Resign, EngineTurn.decide(lost, Opponent.FULL_STRENGTH, movesPlayed = 40))
        assertEquals("a handicap game starts far behind", played("C3"), EngineTurn.decide(lost, Opponent.TEACHER, movesPlayed = 39))
    }

    @Test
    fun `the engine plays on while it has a chance`() {
        val hope = result(Stone.WHITE, move("C3", 20.0), blackWinrate = 0.9)
        val close = result(Stone.WHITE, move("C3", 10.0), blackWinrate = 0.99)

        assertEquals(played("C3"), EngineTurn.decide(hope, Opponent.TEACHER, movesPlayed = 60))
        assertEquals(played("C3"), EngineTurn.decide(close, Opponent.TEACHER, movesPlayed = 60))
    }
}
