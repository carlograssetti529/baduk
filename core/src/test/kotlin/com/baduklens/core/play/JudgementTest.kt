package com.baduklens.core.play

import com.baduklens.core.model.Stone
import com.baduklens.core.play.PlayFixtures.at
import com.baduklens.core.play.PlayFixtures.choice
import com.baduklens.core.play.PlayFixtures.judgement
import com.baduklens.core.play.PlayFixtures.move
import com.baduklens.core.play.PlayFixtures.result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JudgementTest {

    @Test
    fun `a position is worth what the engine's first choice is worth`() {
        // The engine's number for the position itself is an average that the weaker moves pull down.
        val search = result(Stone.BLACK, move("C3", 4.0, visits = 20), move("D4", -6.0, visits = 10)).copy(blackScoreLead = 0.7)

        assertEquals(4.0, Judgement.of(search).blackLead, 0.0)
        assertEquals(30, Judgement.of(search).visits)
    }

    @Test
    fun `a search that found no move gives the engine's number for the position`() {
        val search = result(Stone.BLACK).copy(blackScoreLead = 0.7, blackWinrate = 0.6)

        assertEquals(Judgement(visits = 0, blackLead = 0.7, blackWinrate = 0.6, choices = emptyList(), complete = true), Judgement.of(search))
    }

    @Test
    fun `the numbers are kept short`() {
        val kept = Judgement.of(result(Stone.BLACK, move("C3", 1.23456, prior = 0.123456)))

        assertEquals(1.23, kept.blackLead, 0.0)
        assertEquals(choice("C3", 1.23, prior = 0.1235), kept.choices.single())
    }

    @Test
    fun `the first choices are kept and the move that is played`() {
        val names = listOf("A1", "B1", "C1", "D1", "E1", "F1", "G1", "H1", "J1")
        val search = result(Stone.BLACK, *names.map { move(it, 1.0) }.toTypedArray())

        assertEquals(names.take(6).map { at(it) }, Judgement.of(search).choices.map { it.move })
        assertEquals((names.take(6) + "H1").map { at(it) }, Judgement.of(search, alsoKeep = at("H1")).choices.map { it.move })
        assertEquals("a first choice is not kept twice", 6, Judgement.of(search, alsoKeep = at("B1")).choices.size)
    }

    @Test
    fun `a search that was stopped gives a rough judgement`() {
        val stopped = result(Stone.BLACK, move("C3", 1.0), isFinal = false)

        assertFalse(Judgement.of(stopped).complete)
        assertTrue("the engine ended the search without a last report", Judgement.of(stopped, complete = true).complete)
    }

    @Test
    fun `a judgement answers from either side and about its moves`() {
        val thought = judgement(2.5, choice("C3", 2.5), choice(null, -1.0))

        assertEquals(2.5, thought.leadFor(Stone.BLACK), 0.0)
        assertEquals(-2.5, thought.leadFor(Stone.WHITE), 0.0)
        assertEquals(-1.0, thought.leadAfter(null)!!, 0.0)
        assertNull("a move the search did not look at", thought.leadAfter(at("D4")))
        assertEquals(1.0, choice(null, -1.0).leadFor(Stone.WHITE), 0.0)
    }
}
